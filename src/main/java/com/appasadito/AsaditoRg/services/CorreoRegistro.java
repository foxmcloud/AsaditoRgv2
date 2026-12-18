package com.appasadito.AsaditoRg.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class CorreoRegistro {
    private static final Logger log = LoggerFactory.getLogger(CorreoRegistro.class);
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final ObjectMapper json;
    private final String token;
    private final String remitente;
    private final CorreoGoogle google;

    public CorreoRegistro(ObjectMapper json, @Value("${RESEND_API_KEY:}") String token,
                          @Value("${ASADITO_MAIL_FROM:}") String remitente, CorreoGoogle google) {
        this.google = google;
        this.json = json;
        this.token = token;
        this.remitente = remitente;
    }

    public void enviar(String email, String codigo) {
        if (google.seleccionado()) {
            google.enviar(email, codigo);
            return;
        }
        if (token.isBlank() || remitente.isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El registro está pausado porque falta configurar el correo.");
        try {
            var mensaje = Map.of("from", remitente, "to", List.of(email),
                    "subject", "Confirmá tu correo en Asadito RG",
                    "text", "Tu código de registro es " + codigo + ". Vence en 10 minutos. "
                            + "Ingresalo en el mismo navegador donde lo pediste. "
                            + "No lo compartas. Si no solicitaste una cuenta, ignorá este mensaje.");
            var request = HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(mensaje)))
                    .build();
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 == 2) return;
            log.warn("Resend rechazó la confirmación (HTTP {})", status);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException | IllegalArgumentException ex) {
            log.warn("Error al enviar la confirmación: {}", ex.getClass().getSimpleName());
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "No pudimos enviar el código. Revisá tu correo y volvé a intentarlo en un minuto.");
    }
}
