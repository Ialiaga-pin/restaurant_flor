package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.web.dto.CierreVista;
import cl.mayor.artifact.pos.web.dto.LineaCierreVista;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private static final URI BREVO_SEND_URI = URI.create("https://api.brevo.com/v3/smtp/email");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String destino;
    private final String remitente;

    public MailService(@Value("${pos.mail.api-key:}") String apiKey,
                       @Value("${pos.mail.destino:}") String destino,
                       @Value("${pos.mail.from:}") String remitente) {
        this.objectMapper = new ObjectMapper();
        this.apiKey = apiKey;
        this.destino = destino;
        this.remitente = remitente;
    }

    public boolean enviarCierre(CierreVista cierre, byte[] csv, boolean prueba) {
        if (apiKey.isBlank() || destino.isBlank() || remitente.isBlank()) {
            log.warn("[CIERRE] Brevo API no configurada (requiere BREVO_API_KEY, MAIL_FROM y MAIL_DESTINO); se omite envío");
            return false;
        }

        try {
            String asunto = (prueba ? "[PRUEBA] " : "") + "Cierre de día " + cierre.getFecha();
            HttpRequest request = HttpRequest.newBuilder(BREVO_SEND_URI)
                    .timeout(Duration.ofSeconds(20))
                    .header("api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(
                            construirMensaje(cierre, csv, prueba, asunto)), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<Void> response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("[CIERRE] correo {} enviado vía Brevo API a {}", prueba ? "de prueba" : "de cierre", destino);
                return true;
            }
            log.warn("[CIERRE] Brevo API rechazó el correo (HTTP {})", response.statusCode());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("[CIERRE] envío por Brevo API interrumpido");
            return false;
        } catch (Exception e) {
            log.warn("[CIERRE] fallo envío por Brevo API (no bloquea cierre): {}", e.getMessage());
            return false;
        }
    }

    private Map<String, Object> construirMensaje(CierreVista cierre, byte[] csv, boolean prueba, String asunto) {
        StringBuilder texto = new StringBuilder("Total ventas: ").append(cierre.getTotalVentas())
                .append("\nÓrdenes: ").append(cierre.getTotalOrdenes()).append("\n\n");
        if (prueba) texto.insert(0, "Este es un correo de prueba. No se cerró el día ni se modificaron órdenes.\n\n");
        for (LineaCierreVista linea : cierre.getLineas()) {
            texto.append(linea.getCantidad()).append(" x ").append(linea.getNombre())
                    .append(" = ").append(linea.getIngresos()).append('\n');
        }

        Map<String, Object> sender = Map.of("email", remitente, "name", "Restaurante POS");
        Map<String, Object> recipient = Map.of("email", destino);
        Map<String, Object> attachment = Map.of(
                "name", "cierre_" + cierre.getFecha() + ".csv",
                "content", Base64.getEncoder().encodeToString(csv));
        return Map.of(
                "sender", sender,
                "to", List.of(recipient),
                "subject", asunto,
                "textContent", texto.toString(),
                "attachment", List.of(attachment));
    }
}
