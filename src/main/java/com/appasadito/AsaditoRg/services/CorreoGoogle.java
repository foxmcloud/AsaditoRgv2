package com.appasadito.AsaditoRg.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.*;

@Service
public class CorreoGoogle {
    private static final Logger log = LoggerFactory.getLogger(CorreoGoogle.class);
    private final ObjectMapper json;
    private final String url;
    private final String clave;
    private final HttpClient client;

    @Autowired
    public CorreoGoogle(ObjectMapper json, @Value("${ASADITO_GMAIL_URL:}") String url,
                        @Value("${ASADITO_GMAIL_SECRET:}") String clave) {
        this(json, url, clave, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build());
    }

    CorreoGoogle(ObjectMapper json, String url, String clave, HttpClient client) {
        this.json = json;
        this.url = url.trim();
        this.clave = clave.trim();
        this.client = client;
    }

    public boolean seleccionado() {
        return !url.isEmpty() || !clave.isEmpty();
    }

    private String solicitud(String email, String codigo) throws GeneralSecurityException, IOException {
        byte[] logo;
        try (var input = new ClassPathResource("static/assets/img/Logo Asadito RG - PNG.png").getInputStream()) {
            logo = input.readAllBytes();
        }
        String datos = json.writeValueAsString(Map.of("email", email, "codigo", codigo,
                "id", UUID.randomUUID().toString(), "fecha", System.currentTimeMillis(), "logo", logo));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(clave.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String firma = Base64.getEncoder().encodeToString(mac.doFinal(datos.getBytes(StandardCharsets.UTF_8)));
        return json.writeValueAsString(Map.of("datos", datos, "firma", firma));
    }

    public void enviar(String email, String codigo) {
        if (!url.matches("https://script[.]google[.]com/macros/s/[a-zA-Z0-9_-]+/exec")
                || !clave.matches("[a-fA-F0-9]{64}")) {
            log.warn("Revisá ASADITO_GMAIL_URL y ASADITO_GMAIL_SECRET");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Falta completar la configuración de Gmail.");
        }
        try {
            var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(solicitud(email, codigo))).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            // ContentService entrega su resultado en una URL temporal. Nunca repetir el POST.
            if (response.statusCode() == 302 || response.statusCode() == 303) {
                URI destino = URI.create(response.headers().firstValue("Location").orElse(""));
                if (!"https".equals(destino.getScheme()) || !"script.googleusercontent.com".equals(destino.getHost()))
                    throw new IOException("Implementación de Apps Script sin acceso público");
                var leer = HttpRequest.newBuilder(destino).timeout(Duration.ofSeconds(10)).GET().build();
                response = client.send(leer, HttpResponse.BodyHandlers.ofString());
            }
            if (response.statusCode() == 200) {
                String estado = json.readTree(response.body()).path("estado").asText();
                if ("enviado".equals(estado)) return;
                if ("cuota".equals(estado)) {
                    log.warn("Se agotó la cuota de correo de Google");
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "Se alcanzó el límite diario de correos. Volvé a intentarlo mañana.");
                }
                log.warn("Apps Script rechazó el envío ({})",
                        Set.of("firma", "invalido", "repetido", "error").contains(estado) ? estado : "desconocido");
            } else {
                log.warn("Apps Script respondió HTTP {}", response.statusCode());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            log.warn("Revisá la implementación de Apps Script y el acceso público ({})", ex.getClass().getSimpleName());
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "No pudimos enviar el código. Volvé a intentarlo en un minuto.");
    }
}
