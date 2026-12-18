package com.appasadito.AsaditoRg.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.net.URI;
import java.net.http.*;
import java.text.NumberFormat;
import java.time.Duration;
import java.util.*;

@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "asadito.avisos.presupuestos", havingValue = "true")
public class CorreoPresupuesto {
    private static final Logger log = LoggerFactory.getLogger(CorreoPresupuesto.class);
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final ObjectMapper json;
    private final String token;
    private final String remitente;

    public CorreoPresupuesto(ObjectMapper json, @Value("${RESEND_API_KEY:}") String token,
                             @Value("${ASADITO_MAIL_FROM:}") String remitente) {
        this.json = json;
        this.token = token;
        this.remitente = remitente;
        if (token.isBlank() || remitente.isBlank()) log.info("Correo de presupuestos desactivado");
    }

    Map<String, Object> mensaje(PresupuestoCreado p) {
        String importe = NumberFormat.getCurrencyInstance(new Locale("es", "AR")).format(p.total);
        return Map.of("from", remitente, "to", List.of(p.email),
                "subject", "AsaditoRG | Presupuesto N.º " + p.id + " guardado",
                "text", "Guardaste un presupuesto en " + p.local + " por " + importe
                        + " (ARS). Podés consultar los cortes y descargar el PDF en Mis presupuestos.");
    }

    @TransactionalEventListener
    public void enviar(PresupuestoCreado p) {
        if (token.isBlank() || remitente.isBlank()) return;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", "presupuesto-" + p.id)
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(mensaje(p))))
                    .build();
            client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, error) -> {
                if (error != null) log.warn("Error de red al notificar presupuesto {}", p.id);
                else if (response.statusCode() / 100 != 2)
                    log.warn("Resend rechazó el aviso del presupuesto {} (HTTP {})", p.id, response.statusCode());
            });
        } catch (Exception ex) {
            log.warn("No se pudo iniciar el aviso del presupuesto {}", p.id);
        }
    }
}
