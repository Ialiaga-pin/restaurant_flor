package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.*;
import cl.mayor.artifact.pos.repositorio.*;
import cl.mayor.artifact.pos.web.dto.SolicitudVista;
import cl.mayor.artifact.pos.web.tiempo.EventoSolicitud;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SolicitudService {
    private static final Logger log = LoggerFactory.getLogger(SolicitudService.class);

    private final SolicitudCambioPrecioRepository solicitudes;
    private final DetalleOrdenRepository detalles;
    private final OrdenRepository ordenes;
    private final NotificadorTiempoReal notificador;
    private final OrdenService ordenService;

    public SolicitudService(SolicitudCambioPrecioRepository solicitudes,
                            DetalleOrdenRepository detalles,
                            OrdenRepository ordenes,
                            NotificadorTiempoReal notificador,
                            OrdenService ordenService) {
        this.solicitudes = solicitudes;
        this.detalles = detalles;
        this.ordenes = ordenes;
        this.notificador = notificador;
        this.ordenService = ordenService;
    }

    private SolicitudVista vistaDe(SolicitudCambioPrecio solicitud) {
        DetalleOrden detalle = solicitud.getDetalle();
        return new SolicitudVista(solicitud.getId(), detalle.getOrden().getId(),
                detalle.getOrden().getMesa().getNumero(), detalle.getVariante().getNombreVariante(),
                detalle.getPrecioUnitario(), solicitud.getPrecioNuevo(), solicitud.getCantidad(), solicitud.getMotivo(),
                solicitud.getSolicitadaPor() != null ? solicitud.getSolicitadaPor().getUsername() : "?",
                solicitud.getEstado().name());
    }

    @Transactional
    public void crear(Long ordenId, Long detalleId, int cantidad, BigDecimal precioNuevo, String motivo,
                      Usuario usuario, boolean esMod) {
        if (esMod) throw new IllegalStateException("El MOD cambia el precio directamente, no lo solicita");
        precioNuevo = validarPrecio(precioNuevo);

        DetalleOrden detalle = detalles.findByIdForUpdate(detalleId)
                .orElseThrow(() -> new IllegalArgumentException("Línea inexistente"));
        if (!detalle.getOrden().getId().equals(ordenId)) {
            throw new IllegalArgumentException("La línea no pertenece a esta orden");
        }
        Orden orden = detalle.getOrden();
        if (orden.getEstado() != OrdenEstado.ABIERTA) {
            throw new IllegalStateException("La orden ya está cerrada");
        }
        if (cantidad < 1 || cantidad > detalle.getCantidad()) {
            throw new IllegalArgumentException("La cantidad debe estar entre 1 y " + detalle.getCantidad());
        }
        if (!esMod && !orden.getCamarero().getId().equals(usuario.getId())) {
            throw new IllegalStateException("No puedes pedir precios en una orden ajena");
        }
        if (solicitudes.existePorDetalleYEstado(detalleId, SolicitudEstado.PENDIENTE)) {
            throw new IllegalStateException("Ya hay una solicitud pendiente para esta línea");
        }

        String textoMotivo = motivo == null ? null : motivo.trim();
        if (textoMotivo != null && textoMotivo.length() > 200) {
            throw new IllegalArgumentException("El motivo no puede superar 200 caracteres");
        }
        if (textoMotivo != null && textoMotivo.isBlank()) textoMotivo = null;

        SolicitudCambioPrecio solicitud = new SolicitudCambioPrecio();
        solicitud.setDetalle(detalle);
        solicitud.setPrecioNuevo(precioNuevo);
        solicitud.setCantidad(cantidad);
        solicitud.setMotivo(textoMotivo);
        solicitud.setSolicitadaPor(usuario);
        SolicitudCambioPrecio guardada = solicitudes.save(solicitud);
        SolicitudVista vista = vistaDe(guardada);
        log.info("[PRECIO] solicitud id={} orden={} linea={} nuevo={} por={}",
                guardada.getId(), ordenId, detalle.getVariante().getNombreVariante(),
                precioNuevo, usuario.getUsername());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificador.solicitudNueva(vista);
            }
        });
    }

    @Transactional
    public void cambiarDirecto(Long ordenId, Long detalleId, BigDecimal precioNuevo, Usuario mod) {
        if (mod == null || !"MOD".equals(mod.getRol())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Solo MOD puede cambiar precios directamente");
        }
        precioNuevo = validarPrecio(precioNuevo);
        DetalleOrden detalle = detalles.findByIdForUpdate(detalleId)
                .orElseThrow(() -> new IllegalArgumentException("Línea inexistente"));
        if (!detalle.getOrden().getId().equals(ordenId)) {
            throw new IllegalArgumentException("La línea no pertenece a esta orden");
        }
        Orden orden = detalle.getOrden();
        if (orden.getEstado() != OrdenEstado.ABIERTA) {
            throw new IllegalStateException("La orden ya está cerrada");
        }

        detalle.setPrecioUnitario(precioNuevo);
        detalle.setSubtotal(precioNuevo.multiply(BigDecimal.valueOf(detalle.getCantidad())));
        detalles.save(detalle);
        orden.setTotal(detalles.totalDe(ordenId));
        log.info("[PRECIO] cambio directo orden={} detalle={} nuevo={} por={}",
                ordenId, detalleId, precioNuevo, mod.getUsername());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificador.ordenCambio(ordenService.vistaOrden(ordenId));
            }
        });
    }

    private BigDecimal validarPrecio(BigDecimal precio) {
        if (precio == null || precio.signum() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor a 0");
        }
        try {
            return precio.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("El precio admite hasta 2 decimales");
        }
    }

    @Transactional(readOnly = true)
    public List<SolicitudVista> pendientes() {
        List<SolicitudVista> vistas = new ArrayList<>();
        for (SolicitudCambioPrecio solicitud : solicitudes.findByEstadoOrderByFechaSolicitudAsc(SolicitudEstado.PENDIENTE)) {
            vistas.add(vistaDe(solicitud));
        }
        return vistas;
    }

    @Transactional
    public void resolver(Long solicitudId, Usuario mod, boolean aprobar) {
        SolicitudCambioPrecio solicitud = solicitudes.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud inexistente"));
        if (solicitud.getEstado() != SolicitudEstado.PENDIENTE) {
            throw new IllegalStateException("La solicitud ya fue resuelta");
        }

        DetalleOrden detalle = solicitud.getDetalle();
        Orden orden = detalle.getOrden();
        if (aprobar && orden.getEstado() != OrdenEstado.ABIERTA) {
            throw new IllegalStateException("No puedes aprobar el cambio: la orden ya está cerrada");
        }

        solicitud.setEstado(aprobar ? SolicitudEstado.APROBADA : SolicitudEstado.RECHAZADA);
        solicitud.setResueltaPor(mod);
        solicitud.setFechaResolucion(OffsetDateTime.now());
        if (aprobar) {
            int cantidadSolicitada = solicitud.getCantidad();
            if (cantidadSolicitada > detalle.getCantidad()) {
                throw new IllegalStateException("No puedes aprobar: ya no quedan suficientes unidades en esta línea");
            }
            if (cantidadSolicitada == detalle.getCantidad()) {
                detalle.setPrecioUnitario(solicitud.getPrecioNuevo());
                detalle.setSubtotal(solicitud.getPrecioNuevo().multiply(BigDecimal.valueOf(cantidadSolicitada)));
                detalle.setPrecioEspecial(true);
                detalles.save(detalle);
            } else {
                detalle.setCantidad(detalle.getCantidad() - cantidadSolicitada);
                detalle.setSubtotal(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad())));
                detalles.save(detalle);
                DetalleOrden separada = new DetalleOrden();
                separada.setOrden(orden);
                separada.setVariante(detalle.getVariante());
                separada.setCantidad(cantidadSolicitada);
                separada.setPrecioUnitario(solicitud.getPrecioNuevo());
                separada.setSubtotal(solicitud.getPrecioNuevo().multiply(BigDecimal.valueOf(cantidadSolicitada)));
                separada.setPrecioEspecial(true);
                detalles.save(separada);
            }
            orden.setTotal(detalles.totalDe(orden.getId()));
        }

        SolicitudVista vista = vistaDe(solicitud);
        Long ordenId = orden.getId();
        log.info("[PRECIO] resolver id={} aprobada={} por={}", solicitudId, aprobar, mod.getUsername());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificador.solicitudResuelta(vista);
                if (aprobar) notificador.ordenCambio(ordenService.vistaOrden(ordenId));
            }
        });
    }
}
