package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.web.dto.CierreVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final JavaMailSender sender;
    private final String destino;
    private final String remitente;
    private final String host;
    private final boolean claveConfigurada;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${pos.mail.destino:}") String destino,
                       @Value("${spring.mail.username:}") String remitente,
                       @Value("${spring.mail.host:}") String host,
                       @Value("${spring.mail.password:}") String clave) {
        this.sender = sender.getIfAvailable();
        this.destino = destino;
        this.remitente = remitente;
        this.host = host;
        this.claveConfigurada = clave != null && !clave.isBlank();
    }

    public boolean enviarCierre(CierreVista cierre, byte[] csv, boolean prueba) {
        if (sender == null || destino == null || destino.isBlank() || host.isBlank()
                || remitente.isBlank() || !claveConfigurada) {
            log.info("[CIERRE] mail no configurado; se omite envío (descarga manual disponible)");
            return false;
        }
        try {
            MimeMessage mensaje = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, StandardCharsets.UTF_8.name());
            helper.setTo(destino);
            helper.setFrom(remitente);
            helper.setSubject((prueba ? "[PRUEBA] " : "") + "Cierre de día " + cierre.getFecha());
            StringBuilder texto = new StringBuilder("Total ventas: ").append(cierre.getTotalVentas())
                    .append("\nÓrdenes: ").append(cierre.getTotalOrdenes()).append("\n\n");
            if (prueba) texto.insert(0, "Este es un correo de prueba. No se cerró el día ni se modificaron órdenes.\n\n");
            cierre.getLineas().forEach(linea -> texto.append(linea.getCantidad()).append(" x ")
                    .append(linea.getNombre()).append(" = ").append(linea.getIngresos()).append('\n'));
            helper.setText(texto.toString());
            helper.addAttachment("cierre_" + cierre.getFecha() + ".csv",
                    new ByteArrayResource(csv), "text/csv; charset=UTF-8");
            sender.send(mensaje);
            log.info("[CIERRE] mail {} enviado a {}", prueba ? "de prueba" : "de cierre", destino);
            return true;
        } catch (Exception e) {
            log.warn("[CIERRE] fallo envío mail (no bloquea cierre): {}", e.getMessage());
            return false;
        }
    }
}
