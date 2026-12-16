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

    public void mesaCambio(MesaVista vista) {
        broker.convertAndSend("/tema/mesas", new MesaEvento(vista));
    }
}
