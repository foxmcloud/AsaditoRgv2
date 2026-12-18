package com.appasadito.AsaditoRg.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CorreoGoogleTests {
    private final ObjectMapper json = new ObjectMapper();
    private final String url = "https://script.google.com/macros/s/prueba/exec";
    private final String clave = "a".repeat(64);
    private final HttpClient http = mock(HttpClient.class);
    private final CorreoGoogle google = new CorreoGoogle(json, url, clave, http);

    @SuppressWarnings("unchecked")
    private HttpResponse<String> respuesta(int status, String contenido) {
        HttpResponse<String> r = mock(HttpResponse.class);
        when(r.statusCode()).thenReturn(status);
        when(r.body()).thenReturn(contenido);
        return r;
    }

    @Test void solicitaConFirmaYLeeLaRedireccionSinReenviarDatos() throws Exception {
        var redireccion = respuesta(302, "");
        var destino = "https://script.googleusercontent.com/macros/echo?prueba";
        when(redireccion.headers()).thenReturn(HttpHeaders.of(Map.of("Location", List.of(destino)), (k,v) -> true));
        when(http.<String>send(any(), any())).thenReturn(redireccion)
                .thenReturn(respuesta(200, "{\"estado\":\"enviado\"}"));
        new CorreoRegistro(json, "", "", google).enviar("usuario@example.com", "01234567");
        var captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, times(2)).send(captor.capture(), any());
        var post = captor.getAllValues().get(0);
        assertEquals("POST", post.method());
        assertEquals(url, post.uri().toString());
        var body = HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
        post.bodyPublisher().orElseThrow().subscribe(new java.util.concurrent.Flow.Subscriber<java.nio.ByteBuffer>() {
            public void onSubscribe(java.util.concurrent.Flow.Subscription s) { body.onSubscribe(s); }
            public void onNext(java.nio.ByteBuffer b) { body.onNext(List.of(b)); }
            public void onError(Throwable t) { body.onError(t); }
            public void onComplete() { body.onComplete(); }
        });
        String raw = body.getBody().toCompletableFuture().join();
        assertFalse(raw.contains(clave));
        var mensaje = json.readTree(raw);
        String datos = mensaje.get("datos").asText();
        var hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(clave.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        assertArrayEquals(hmac.doFinal(datos.getBytes(StandardCharsets.UTF_8)), mensaje.get("firma").binaryValue());
        assertEquals("01234567", json.readTree(datos).get("codigo").asText());
        assertTrue(json.readTree(datos).get("logo").binaryValue().length > 1000);
        var get = captor.getValue();
        assertEquals("GET", get.method());
        assertTrue(get.bodyPublisher().isEmpty());
        assertEquals(destino, get.uri().toString());
    }

    @Test void noAdmiteRespuestaDeLoginNiErrorDeFirmaNiCuotaAgotada() throws Exception {
        var login = respuesta(200, "<html>Login</html>");
        when(http.<String>send(any(), any())).thenReturn(login)
                .thenReturn(respuesta(200, "{\"estado\":\"firma\"}"))
                .thenReturn(respuesta(200, "{\"estado\":\"cuota\"}"));
        for (var status : List.of(HttpStatus.BAD_GATEWAY, HttpStatus.BAD_GATEWAY, HttpStatus.SERVICE_UNAVAILABLE)) {
            var error = assertThrows(ResponseStatusException.class, () -> google.enviar("usuario@example.com", "01234567"));
            assertEquals(status, error.getStatus());
        }
    }

    @Test void configuracionIncompletaNoEnviaPorOtroProveedor() {
        assertFalse(new CorreoGoogle(json, "", "", http).seleccionado());
        var incorrecto = new CorreoGoogle(json, url, "", http);
        assertTrue(incorrecto.seleccionado());
        assertThrows(ResponseStatusException.class, () -> incorrecto.enviar("usuario@example.com", "01234567"));
        verifyNoInteractions(http);
    }
}
