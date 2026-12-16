PASO 1 — config/WebSocketConfig.java
package cl.mayor.artifact.pos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /tema → donde el servidor EMITE (suscriptores leen aquí)
        // /app  → donde los clientes ENVÍAN (siempre lo definimos aunque no se use hoy)
        registry.enableSimpleBroker("/tema");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // El endpoint al que se conectan los navegadores/celulares
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")   // cualquier origen (dev + Render)
                .withSockJS();                   // fallback para navegadores viejos
    }
}

PASO 2 — web/tiempo/MesaEvento.java (el DTO del evento)

package cl.mayor.artifact.pos.web.tiempo;

import cl.mayor.artifact.pos.web.dto.MesaVista;

public record MesaEvento(MesaVista mesa) {}


PASO 3 — servicio/NotificadorTiempoReal.java

package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.web.dto.MesaVista;
import cl.mayor.artifact.pos.web.tiempo.MesaEvento;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificadorTiempoReal {

    private final SimpMessagingTemplate broker;

    public NotificadorTiempoReal(SimpMessagingTemplate broker) {
        this.broker = broker;
    }

    /** Llamado DESPUÉS del commit de la transacción (evita duplicar trabajo). */
    public void mesaCambio(MesaVista vista) {
        broker.convertAndSend("/tema/mesas", new MesaEvento(vista));
    }
}

PASO 4 — MesaService.java (pequeña actualización)
Agrega al final una consulta para traer una sola mesa con su orden (para emitir tras ocupar/finalizar), y llama al notificador después del commit con TransactionSynchronization:

package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.*;
import cl.mayor.artifact.pos.repositorio.MesaRepository;
import cl.mayor.artifact.pos.repositorio.OrdenRepository;
import cl.mayor.artifact.pos.web.dto.MesaVista;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class MesaService {

    private final MesaRepository mesas;
    private final OrdenRepository ordenes;
    private final NotificadorTiempoReal notificador;

    public MesaService(MesaRepository mesas, OrdenRepository ordenes,
                       NotificadorTiempoReal notificador) {
        this.mesas = mesas;
        this.ordenes = ordenes;
        this.notificador = notificador;
    }

    @Transactional(readOnly = true)
    public List<MesaVista> vistaMesas(Long usuarioActualId) {
        List<Mesa> todas = mesas.findAllByOrderByNumeroAsc();
        Map<Long, Long> abiertaPorMesa = new HashMap<>();
        for (Orden o : ordenes.findByEstado(OrdenEstado.ABIERTA)) {
            abiertaPorMesa.put(o.getMesa().getId(), o.getId());
        }
        List<MesaVista> vista = new ArrayList<>();
        for (Mesa m : todas) {
            vista.add(construirVista(m, abiertaPorMesa.get(m.getId()), usuarioActualId));
        }
        return vista;
    }

    /** Trae la vista de UNA sola mesa para emitir tras un cambio. */
    @Transactional(readOnly = true)
    public MesaVista vistaDeMesa(Long mesaId, Long usuarioActualId) {
        Mesa m = mesas.findById(mesaId).orElseThrow();
        Long ordenId = ordenes.findByMesaIdAndEstado(mesaId, OrdenEstado.ABIERTA)
                              .map(o -> o.getId()).orElse(null);
        return construirVista(m, ordenId, usuarioActualId);
    }

    private MesaVista construirVista(Mesa m, Long ordenId, Long usuarioActualId) {
        String atiende = m.getLockedBy() != null ? m.getLockedBy().getUsername() : null;
        boolean mia = m.getLockedBy() != null && m.getLockedBy().getId().equals(usuarioActualId);
        return new MesaVista(m.getId(), m.getNumero(), m.getEstado().name(),
                             atiende, ordenId, mia);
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
        emitirDespuesDeCommit(mesaId);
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
        emitirDespuesDeCommit(mesaId);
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
        emitirDespuesDeCommit(mesaId);
    }

    /** Emite SOLO cuando la transacción hizo commit (evita eventos de rollback). */
    private void emitirDespuesDeCommit(Long mesaId) {
        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {
                @Override public void afterCommit() {
                    // Fuera de la TX: abrir otra readOnly corta para leer el estado final
                    notificador.mesaCambio(vistaDeMesa(mesaId, null));
                }
            });
    }
}

PASO 5 — templates/mesas.html (agregar cliente STOMP)
Agrega esto antes del </body>:

<script src="https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/stompjs@2.3.3/lib/stomp.min.js"></script>
<script th:inline="javascript">
    const usuarioActualId = /*[[${usuario.id}]]*/ 0;
    const esMod = /*[[${esMod}]]*/ false;

    /** Convierte el JSON de MesaVista en las clases y botones que ya dibujamos. */
    function renderMesa(m) {
        const card = document.createElement('div');
        card.className = 'mesa-card mesa-' + m.estado.toLowerCase();
        let html = `
            <span class="mesa-numero">${m.numero}</span>
            <span class="mesa-estado">${m.estado}</span>
            ${m.atiende ? `<span class="mesa-atiende">👤 ${m.atiende}</span>` : ''}
        `;
        if (m.estado === 'LIBRE') {
            html += `<form action="/camarero/mesas/${m.id}/ocupar" method="post">
                       <button class="btn-mesa" type="submit">Ocupar</button>
                     </form>`;
        } else if (m.ordenAbiertaId) {
            const puedeCobrar = m.mia || esMod;
            if (puedeCobrar) {
                html += `<form action="/camarero/ordenes/${m.ordenAbiertaId}/finalizar" method="post">
                           <button class="btn-mesa btn-cobrar" type="submit">Cobrar</button>
                         </form>`;
            }
            if (esMod) {
                html += `<form action="/camarero/ordenes/${m.ordenAbiertaId}/anular" method="post">
                           <button class="btn-mesa btn-anular" type="submit">Anular</button>
                         </form>`;
            }
        }
        card.innerHTML = html;
        return card;
    }

    /** Reemplaza en el DOM SOLO la mesa que cambió (repintado incremental). */
    function aplicarCambio(vista) {
        const grid = document.querySelector('.mesas-grid');
        const cards = grid.querySelectorAll('.mesa-card');
        // Las tarjetas vienen ordenadas por número; usamos m.numero como índice 1-based
        const idx = vista.numero - 1;
        if (cards[idx]) {
            cards[idx].replaceWith(renderMesa(vista));
        }
    }

    /** Conexión STOMP + resync al reconectar. */
    function conectar() {
        const socket = new SockJS('/ws');
        const stomp = Stomp.over(socket);
        stomp.debug = () => {};  // silencio, menos ruido en consola móvil
        stomp.connect({}, function(frame) {
            // 1) Resync: trae el estado actual desde el servidor (por si se perdió algo)
            fetch('/camarero/mesas', { headers: {'Accept':'text/html'} })
                .then(() => location.reload())   // forma simple y robusta de resync
                .catch(() => {});
            // 2) Suscripción: repintado incremental de aquí en adelante
            stomp.subscribe('/tema/mesas', function(msg) {
                try {
                    const evento = JSON.parse(msg.body);
                    aplicarCambio(evento.mesa);
                } catch(e) { console.warn('evento WS mal formado', e); }
            });
        }, function(error) {
            console.warn('WS cayó, reintentando en 3s', error);
            setTimeout(conectar, 3000);
        });
    }

    conectar();
</script>


PASO 6 — Ajuste de seguridad (permitir el handshake WS)

.requestMatchers("/ws/**", "/health", "/login", "/css/**", "/favicon.ico").permitAll()