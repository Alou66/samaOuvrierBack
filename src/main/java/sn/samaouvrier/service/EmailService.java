package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Envoi d'emails transactionnels via l'API Brevo (https://api.brevo.com/v3/smtp/email).
 * Best effort : un échec d'envoi est journalisé mais ne remonte jamais d'exception —
 * un email raté ne doit jamais faire échouer l'opération métier qui le déclenche.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final RestClient brevoRestClient;

    @Value("${brevo.sender.email}")
    private String senderEmail;

    @Value("${brevo.sender.name}")
    private String senderName;

    public void send(String toEmail, String toName, String subject, String htmlContent) {
        if (toEmail == null || toEmail.isBlank()) return;
        try {
            Map<String, Object> body = Map.of(
                    "sender", Map.of("name", senderName, "email", senderEmail),
                    "to", List.of(Map.of("email", toEmail, "name", toName != null ? toName : toEmail)),
                    "subject", subject,
                    "htmlContent", htmlContent
            );
            brevoRestClient.post()
                    .uri("/smtp/email")
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.error("[EmailService] Échec d'envoi d'email à {} (sujet: {}) : {}", toEmail, subject, e.getMessage());
        }
    }
}
