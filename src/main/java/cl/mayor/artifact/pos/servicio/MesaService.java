package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.*;
import cl.mayor.artifact.pos.repositorio.MesaRepository;
import cl.mayor.artifact.pos.repositorio.OrdenRepository;
import cl.mayor.artifact.pos.web.dto.MesaVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MesaService {
    private static final Logger log = LoggerFactory.getLogger(MesaService.class);

    private final MesaRepository mesas;
    private final OrdenRepository ordenes;
    private final NotificadorTiempoReal notificador;

    public MesaService(MesaRepository mesas, OrdenRepository ordenes, NotificadorTiempoReal notificador) {
        this.mesas = mesas;
        this.ordenes = ordenes;
        this.notificador = notificador;
    }

    /**
     * Construye la vista DENTRO de la transacción: aquí la sesión está abierta,
     * así que despertar m.getLockedBy() es seguro. Devuelve datos planos.
     */
    @Transactional(readOnly = true)
    public List<MesaVista> vistaMesas(Long usuarioActualId) {
        // 1 query: todas las mesas
        List<Mesa> todas = mesas.findAllByOrderByNumeroAsc();
        // 1 query: todas las órdenes abiertas -> mapa mesaId -> ordenId (sin N+1)
        Map<Long, Long> abiertaPorMesa = new HashMap<>();
        for (Orden o : ordenes.findByEstado(OrdenEstado.ABIERTA)) {
            abiertaPorMesa.put(o.getMesa().getId(), o.getId());
        }

        List<MesaVista> vista = new ArrayList<>();
        for (Mesa m : todas) {
            String atiende = null;
            boolean mia = false;
            if (m.getLockedBy() != null) {
                atiende = m.getLockedBy().getUsername();   // sesión ABIERTA: seguro
                mia = m.getLockedBy().getId().equals(usuarioActualId);
            }
            vista.add(new MesaVista(
                    m.getId(),
                    m.getNumero(),
                    m.getEstado().name(),
                    atiende,
                    abiertaPorMesa.get(m.getId()),
                    mia,
                    minutosDesde(m.getLockedDesde()), inicioEpochMillis(m.getLockedDesde())));
        }
        return vista;
    }

    @Transactional(readOnly = true)
    public MesaVista vistaDeMesa(Long mesaId, Long usuarioActualId) {
        Mesa m = mesas.findById(mesaId).orElseThrow();
        Long ordenId = ordenes.findByMesaIdAndEstado(mesaId, OrdenEstado.ABIERTA)
                .map(Orden::getId).orElse(null);
        String atiende = m.getLockedBy() != null ? m.getLockedBy().getUsername() : null;
        boolean mia = m.getLockedBy() != null && m.getLockedBy().getId().equals(usuarioActualId);
        return new MesaVista(m.getId(), m.getNumero(), m.getEstado().name(), atiende, ordenId, mia,
                minutosDesde(m.getLockedDesde()), inicioEpochMillis(m.getLockedDesde()));
    }

    @Transactional
    public Orden ocupar(Long mesaId, Usuario camarero) {
        int filas = mesas.marcarOcupada(mesaId, camarero.getId(), OffsetDateTime.now());
        if (filas == 0) {
            throw new IllegalStateException("La mesa ya fue tomada por otro camarero");
        }
        Mesa mesa = mesas.findById(mesaId).orElseThrow();
        Orden orden = new Orden();
        orden.setMesa(mesa);
        orden.setCamarero(camarero);
        orden.setEstado(OrdenEstado.ABIERTA);
        orden.setTotal(BigDecimal.ZERO);
        Orden guardada = ordenes.save(orden);
        MesaVista vista = construirVista(mesa, guardada.getId(), camarero.getId());
        log.info("[MESAS] ocupar mesa={} user={}", mesa.getNumero(), camarero.getUsername());
        emitirDespuesDeCommit(vista);
        return guardada;
    }

    @Transactional
    public void finalizar(Long ordenId, Usuario usuario, boolean esMod) {
        Orden orden = ordenes.findById(ordenId)
                .orElseThrow(() -> new IllegalArgumentException("Orden inexistente"));
        if (orden.getEstado() != OrdenEstado.ABIERTA) {
            throw new IllegalStateException("La orden ya está cerrada");
        }
        if (!esMod && !orden.getCamarero().getId().equals(usuario.getId())) {
            throw new IllegalStateException("No puedes cerrar una orden ajena");
        }
        orden.setEstado(OrdenEstado.FINALIZADA);
        orden.setFechaCierre(OffsetDateTime.now());
        Long mesaId = orden.getMesa().getId();
        mesas.liberar(mesaId);
        Mesa m2 = mesas.findById(mesaId).orElseThrow();
        log.info("[MESAS] {} mesa={} orden={}", orden.getEstado(), m2.getNumero(), ordenId);
        emitirDespuesDeCommit(construirVista(m2, null, usuario != null ? usuario.getId() : null));
    }

    @Transactional
    public void anular(Long ordenId) {
        Orden orden = ordenes.findById(ordenId)
                .orElseThrow(() -> new IllegalArgumentException("Orden inexistente"));
        if (orden.getEstado() != OrdenEstado.ABIERTA) {
            throw new IllegalStateException("Solo se anulan órdenes abiertas");
        }
        orden.setEstado(OrdenEstado.ANULADA);
        orden.setFechaCierre(OffsetDateTime.now());
        Long mesaId = orden.getMesa().getId();
        mesas.liberar(mesaId);
        Mesa m2 = mesas.findById(mesaId).orElseThrow();
        log.info("[MESAS] {} mesa={} orden={}", orden.getEstado(), m2.getNumero(), ordenId);
        emitirDespuesDeCommit(construirVista(m2, null, null));
    }

    private MesaVista construirVista(Mesa mesa, Long ordenId, Long usuarioActualId) {
        String atiende = mesa.getLockedBy() != null ? mesa.getLockedBy().getUsername() : null;
        boolean mia = mesa.getLockedBy() != null && mesa.getLockedBy().getId().equals(usuarioActualId);
        return new MesaVista(mesa.getId(), mesa.getNumero(), mesa.getEstado().name(), atiende, ordenId, mia,
                minutosDesde(mesa.getLockedDesde()), inicioEpochMillis(mesa.getLockedDesde()));
    }

    private Long minutosDesde(OffsetDateTime desde) {
        if (desde == null) return null;
        return Math.max(1, Duration.between(desde, OffsetDateTime.now()).toMinutes());
    }

    private Long inicioEpochMillis(OffsetDateTime desde) {
        return desde == null ? null : desde.toInstant().toEpochMilli();
    }

    private void emitirDespuesDeCommit(MesaVista vista) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificador.mesaCambio(vista);
            }
        });
    }
}
