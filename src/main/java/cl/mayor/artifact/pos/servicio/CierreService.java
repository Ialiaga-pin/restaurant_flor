package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.*;
import cl.mayor.artifact.pos.repositorio.*;
import cl.mayor.artifact.pos.web.dto.CierreVista;
import cl.mayor.artifact.pos.web.dto.LineaCierreVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class CierreService {
    private static final Logger log = LoggerFactory.getLogger(CierreService.class);
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private final OrdenRepository ordenes;
    private final DetalleOrdenRepository detalles;
    private final MesaRepository mesas;
    private final CierreDiaRepository cierres;
    private final DetalleCierreDiaRepository detallesCierre;
    private final VarianteProductoRepository variantes;
    private final MailService mail;
    private final NotificadorTiempoReal notificador;

    public CierreService(OrdenRepository ordenes, DetalleOrdenRepository detalles, MesaRepository mesas,
                         CierreDiaRepository cierres, DetalleCierreDiaRepository detallesCierre,
                         VarianteProductoRepository variantes, MailService mail, NotificadorTiempoReal notificador) {
        this.ordenes = ordenes;
        this.detalles = detalles;
        this.mesas = mesas;
        this.cierres = cierres;
        this.detallesCierre = detallesCierre;
        this.variantes = variantes;
        this.mail = mail;
        this.notificador = notificador;
    }

    private OffsetDateTime[] rango(LocalDate fecha) {
        return new OffsetDateTime[]{fecha.atStartOfDay(ZONA).toOffsetDateTime(),
                fecha.plusDays(1).atStartOfDay(ZONA).toOffsetDateTime()};
    }

    @Transactional(readOnly = true)
    public CierreVista resumenHoy() {
        LocalDate hoy = LocalDate.now(ZONA);
        CierreVista guardado = desdeCierreGuardado(hoy);
        if (guardado != null) return guardado;
        OffsetDateTime[] intervalo = rango(hoy);
        return desdeVentas(hoy, intervalo, detalles.agregadoDelDia(intervalo[0], intervalo[1]));
    }

    private CierreVista desdeVentas(LocalDate fecha, OffsetDateTime[] intervalo, List<Object[]> filas) {
        List<LineaCierreVista> lineas = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Object[] fila : filas) {
            BigDecimal ingresos = (BigDecimal) fila[3];
            total = total.add(ingresos);
            lineas.add(new LineaCierreVista((String) fila[0], (String) fila[1],
                    ((Number) fila[2]).intValue(), ingresos));
        }
        int cantidadOrdenes = Math.toIntExact(ordenes.countByEstadoAndFechaCreacionGreaterThanEqualAndFechaCreacionLessThan(
                OrdenEstado.FINALIZADA, intervalo[0], intervalo[1]));
        return new CierreVista(fecha.toString(), total, cantidadOrdenes, lineas);
    }

    private CierreVista desdeCierreGuardado(LocalDate fecha) {
        return cierres.findByFecha(fecha).map(cierre -> {
            List<LineaCierreVista> lineas = new ArrayList<>();
            for (DetalleCierreDia detalle : detallesCierre.findByCierreIdOrderByIdAsc(cierre.getId())) {
                VarianteProducto variante = detalle.getVariante();
                lineas.add(new LineaCierreVista(variante.getCodigo(), variante.getNombreVariante(),
                        detalle.getCantidad(), detalle.getIngresos()));
            }
            return new CierreVista(cierre.getFecha().toString(), cierre.getTotalVentas(),
                    cierre.getTotalOrdenes(), lineas);
        }).orElse(null);
    }

    @Transactional
    public CierreVista cerrarDia(Usuario mod) {
        LocalDate hoy = LocalDate.now(ZONA);
        long abiertas = ordenes.countByEstado(OrdenEstado.ABIERTA);
        if (abiertas > 0) {
            throw new IllegalStateException("Hay " + abiertas + " órdenes abiertas; ciérralas o anúlalas antes");
        }
        if (cierres.existsByFecha(hoy)) {
            throw new IllegalStateException("El día " + hoy + " ya está cerrado");
        }

        OffsetDateTime[] intervalo = rango(hoy);
        CierreVista vista = desdeVentas(hoy, intervalo,
                detalles.agregadoDelDia(intervalo[0], intervalo[1]));
        int anuladas = Math.toIntExact(ordenes.countByEstadoAndFechaCreacionGreaterThanEqualAndFechaCreacionLessThan(
                OrdenEstado.ANULADA, intervalo[0], intervalo[1]));

        CierreDia cierre = new CierreDia();
        cierre.setFecha(hoy);
        cierre.setTotalVentas(vista.getTotalVentas());
        cierre.setTotalOrdenes(vista.getTotalOrdenes());
        cierre.setOrdenesAnuladas(anuladas);
        cierre.setCerradoPor(mod);
        cierres.save(cierre);

        for (LineaCierreVista linea : vista.getLineas()) {
            VarianteProducto variante = buscarVariante(linea.getCodigo());
            DetalleCierreDia detalle = new DetalleCierreDia();
            detalle.setCierre(cierre);
            detalle.setVariante(variante);
            detalle.setCantidad(linea.getCantidad());
            detalle.setIngresos(linea.getIngresos());
            detallesCierre.save(detalle);
        }

        int borradosDetalle = detalles.purgarDetalles(intervalo[1]);
        int borradasOrdenes = ordenes.purgarOrdenes(intervalo[1]);
        int mesasLiberadas = mesas.liberarTodas();
        log.info("[CIERRE] user={} fecha={} total={} ordenes={} purga(det={},ord={},mesas={})",
                mod.getUsername(), hoy, vista.getTotalVentas(), vista.getTotalOrdenes(),
                borradosDetalle, borradasOrdenes, mesasLiberadas);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificador.cierre();
                mail.enviarCierre(vista, csv(vista), false);
            }
        });
        return vista;
    }

    @Transactional(readOnly = true)
    public boolean enviarCorreoPrueba() {
        CierreVista vista = resumenHoy();
        return mail.enviarCierre(vista, csv(vista), true);
    }

    private VarianteProducto buscarVariante(String codigo) {
        return variantes.findByCodigo(codigo).orElseThrow();
    }

    @Transactional(readOnly = true)
    public byte[] csvHoy() {
        return csv(resumenHoy());
    }

    private byte[] csv(CierreVista cierre) {
        StringBuilder csv = new StringBuilder("Fecha;Código;Variante;Cantidad;Ingresos\n");
        cierre.getLineas().forEach(linea -> csv.append(cierre.getFecha()).append(';')
                .append(celda(linea.getCodigo())).append(';').append(celda(linea.getNombre())).append(';')
                .append(linea.getCantidad()).append(';').append(linea.getIngresos()).append('\n'));
        csv.append(cierre.getFecha()).append(";TOTAL;Órdenes ").append(cierre.getTotalOrdenes())
                .append(";;").append(cierre.getTotalVentas()).append('\n');
        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private String celda(String valor) {
        if (valor == null) return "";
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
