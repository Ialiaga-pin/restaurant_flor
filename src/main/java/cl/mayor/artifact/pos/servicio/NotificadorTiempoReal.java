package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.web.dto.MesaVista;
import cl.mayor.artifact.pos.web.dto.OrdenVista;
import cl.mayor.artifact.pos.web.dto.StockVista;
import cl.mayor.artifact.pos.web.tiempo.MesaEvento;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificadorTiempoReal {

    private final SimpMessagingTemplate broker;

    public NotificadorTiempoReal(SimpMessagingTemplate broker) {
        this.broker = broker;
    }

    public void mesaCambio(MesaVista vista) {
        broker.convertAndSend("/tema/mesas", new MesaEvento(vista));
    }

    public void stockCambio(StockVista stock) {
        broker.convertAndSend("/tema/stock", stock);
    }

    public void ordenCambio(OrdenVista orden) {
        broker.convertAndSend("/tema/orden/" + orden.getId(), orden);
    }

    public void cierre() {
        broker.convertAndSend("/tema/sistema", (Object) java.util.Map.of("tipo", "CIERRE"));
    }
}
