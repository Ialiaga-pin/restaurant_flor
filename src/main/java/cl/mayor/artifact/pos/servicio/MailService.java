package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.web.dto.CierreVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final JavaMailSender sender;
    private final String destino;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${pos.mail.destino:}") String destino) {
        this.sender = sender.getIfAvailable();
        this.destino = destino;
    }

    public void enviarCierre(CierreVista cierre) {
        if (sender == null || destino == null || destino.isBlank()) {
            log.info("[CIERRE] mail no configurado; se omite envío (descarga manual disponible)");
            return;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setTo(destino);
            mensaje.setSubject("Cierre de día " + cierre.getFecha());
            StringBuilder texto = new StringBuilder("Total ventas: ").append(cierre.getTotalVentas())
                    .append("\nÓrdenes: ").append(cierre.getTotalOrdenes()).append("\n\n");
            cierre.getLineas().forEach(linea -> texto.append(linea.getCantidad()).append(" x ")
                    .append(linea.getNombre()).append(" = ").append(linea.getIngresos()).append('\n'));
            mensaje.setText(texto.toString());
            sender.send(mensaje);
            log.info("[CIERRE] mail enviado a {}", destino);
        } catch (Exception e) {
            log.warn("[CIERRE] fallo envío mail (no bloquea cierre): {}", e.getMessage());
        }
    }
}
