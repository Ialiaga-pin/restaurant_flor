package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.web.dto.MesaVista;
import cl.mayor.artifact.pos.web.dto.OrdenVista;
import cl.mayor.artifact.pos.web.dto.StockVista;
import cl.mayor.artifact.pos.web.dto.VarianteVista;
import cl.mayor.artifact.pos.web.tiempo.MesaEvento;
import cl.mayor.artifact.pos.web.tiempo.EventoSolicitud;
import cl.mayor.artifact.pos.web.dto.SolicitudVista;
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

    public void catalogoCambio(java.util.List<VarianteVista> catalogo) {
        broker.convertAndSend("/tema/catalogo", catalogo);
    }

    public void ordenCambio(OrdenVista orden) {
        broker.convertAndSend("/tema/orden/" + orden.getId(), orden);
    }

    public void cierre() {
        broker.convertAndSend("/tema/sistema", (Object) java.util.Map.of("tipo", "CIERRE"));
    }

    public void solicitudNueva(SolicitudVista vista) {
        broker.convertAndSend("/tema/solicitudes", (Object) new EventoSolicitud("NUEVA", vista));
    }

    public void solicitudResuelta(SolicitudVista vista) {
        broker.convertAndSend("/tema/solicitudes", (Object) new EventoSolicitud("RESUELTA", vista));
    }

}
