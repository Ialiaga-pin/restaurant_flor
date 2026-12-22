package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.*;
import cl.mayor.artifact.pos.repositorio.*;
import cl.mayor.artifact.pos.web.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrdenService {
    private static final Logger log = LoggerFactory.getLogger(OrdenService.class);

    private final OrdenRepository ordenes;
    private final VarianteProductoRepository variantes;
    private final DetalleOrdenRepository detalles;
    private final NotificadorTiempoReal notificador;

    public OrdenService(OrdenRepository ordenes, VarianteProductoRepository variantes,
                       DetalleOrdenRepository detalles, NotificadorTiempoReal notificador) {
        this.ordenes = ordenes;
        this.variantes = variantes;
        this.detalles = detalles;
        this.notificador = notificador;
    }

    @Transactional(readOnly = true)
    public List<VarianteVista> catalogo() {
        List<VarianteVista> out = new ArrayList<>();
        for (VarianteProducto v : variantes.findAllConProducto()) {
            if (cl.mayor.artifact.pos.dominio.Producto.CATEGORIA_ARCHIVO.equals(v.getProducto().getNombre())) continue;
            out.add(new VarianteVista(v.getId(), v.getCodigo(), v.getNombreVariante(),
                    v.getProducto().getNombre(), v.getPrecio(), v.getStockActual(),
                    Boolean.TRUE.equals(v.getDisponible())));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public OrdenVista vistaOrden(Long ordenId) {
        Orden o = ordenes.findById(ordenId)
                .orElseThrow(() -> new IllegalArgumentException("Orden inexistente"));
        List<LineaVista> lineas = new ArrayList<>();
        for (DetalleOrden d : detalles.findByOrdenIdOrderByIdAsc(ordenId)) {
            lineas.add(new LineaVista(d.getId(), d.getVariante().getNombreVariante(), d.getCantidad(),
                    d.getPrecioUnitario(), d.getSubtotal(), d.isPrecioEspecial()));
        }
        return new OrdenVista(o.getId(), o.getMesa().getNumero(), o.getEstado().name(), o.getTotal(), lineas);
    }

    private Orden validar(Long ordenId, Usuario usuario, boolean esMod) {
        Orden orden = ordenes.findById(ordenId)
                .orElseThrow(() -> new IllegalArgumentException("Orden inexistente"));
        if (orden.getEstado() != OrdenEstado.ABIERTA)
            throw new IllegalStateException("La orden ya está cerrada");
        if (!esMod && !orden.getCamarero().getId().equals(usuario.getId()))
            throw new IllegalStateException("No puedes modificar una orden ajena");
        return orden;
    }

    @Transactional
    public ResultadoOrden agregarItem(Long ordenId, Long varianteId, int cantidad, Usuario usuario, boolean esMod) {
        if (cantidad < 1) throw new IllegalArgumentException("Cantidad debe ser >= 1");
        Orden orden = validar(ordenId, usuario, esMod);
        if (variantes.descontarStock(varianteId, cantidad) == 0)
            throw new IllegalStateException("Stock insuficiente o producto no disponible");

        VarianteProducto variante = variantes.findById(varianteId)
                .orElseThrow(() -> new IllegalArgumentException("Producto inexistente"));
        DetalleOrden detalle = detalles.findByOrdenIdOrderByIdAsc(ordenId).stream()
                .filter(d -> d.getVariante().getId().equals(varianteId)
                        && d.getPrecioUnitario().compareTo(variante.getPrecio()) == 0)
                .findFirst().orElse(null);
        if (detalle != null) {
            detalle.setCantidad(detalle.getCantidad() + cantidad);
            detalle.setSubtotal(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad())));
        } else {
            detalle = new DetalleOrden();
            detalle.setOrden(orden);
            detalle.setVariante(variante);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(variante.getPrecio());
            detalle.setSubtotal(variante.getPrecio().multiply(BigDecimal.valueOf(cantidad)));
        }
        detalles.save(detalle);
        orden.setTotal(detalles.totalDe(ordenId));
        log.info("[ORDEN] agregar orden={} variante={} cant={} stock={}",
                ordenId, variante.getCodigo(), cantidad, variante.getStockActual());
        return publicar(ordenId, varianteId);
    }

    @Transactional
    public ResultadoOrden mas(Long ordenId, Long detalleId, Usuario usuario, boolean esMod) {
        DetalleOrden detalle = lineaDe(ordenId, detalleId, usuario, esMod);
        return agregarItem(ordenId, detalle.getVariante().getId(), 1, usuario, esMod);
    }

    @Transactional
    public ResultadoOrden menos(Long ordenId, Long detalleId, Usuario usuario, boolean esMod) {
        DetalleOrden detalle = lineaDe(ordenId, detalleId, usuario, esMod);
        Long varianteId = detalle.getVariante().getId();
        variantes.sumarStock(varianteId, 1);
        if (detalle.getCantidad() <= 1) {
            detalles.delete(detalle);
        } else {
            detalle.setCantidad(detalle.getCantidad() - 1);
            detalle.setSubtotal(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad())));
            detalles.save(detalle);
        }
        ordenes.findById(ordenId).orElseThrow().setTotal(detalles.totalDe(ordenId));
        log.info("[ORDEN] menos orden={} detalle={}", ordenId, detalleId);
        return publicar(ordenId, varianteId);
    }

    @Transactional
    public ResultadoOrden quitar(Long ordenId, Long detalleId, Usuario usuario, boolean esMod) {
        DetalleOrden detalle = lineaDe(ordenId, detalleId, usuario, esMod);
        Long varianteId = detalle.getVariante().getId();
        int devueltos = detalle.getCantidad();
        variantes.sumarStock(varianteId, devueltos);
        detalles.delete(detalle);
        ordenes.findById(ordenId).orElseThrow().setTotal(detalles.totalDe(ordenId));
        log.info("[ORDEN] quitar orden={} detalle={} devuelto={}", ordenId, detalleId, devueltos);
        return publicar(ordenId, varianteId);
    }

    private DetalleOrden lineaDe(Long ordenId, Long detalleId, Usuario usuario, boolean esMod) {
        validar(ordenId, usuario, esMod);
        DetalleOrden detalle = detalles.findById(detalleId)
                .orElseThrow(() -> new IllegalArgumentException("Línea inexistente"));
        if (!detalle.getOrden().getId().equals(ordenId))
            throw new IllegalArgumentException("La línea no pertenece a esta orden");
        return detalle;
    }

    private ResultadoOrden publicar(Long ordenId, Long varianteId) {
        OrdenVista ordenVista = vistaOrden(ordenId);
        VarianteProducto variante = variantes.findById(varianteId)
                .orElseThrow(() -> new IllegalArgumentException("Producto inexistente"));
        StockVista stockVista = new StockVista(variante.getId(), variante.getStockActual(),
                Boolean.TRUE.equals(variante.getDisponible()));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificador.stockCambio(stockVista);
                notificador.ordenCambio(ordenVista);
            }
        });
        return new ResultadoOrden(ordenVista, stockVista);
    }
}
