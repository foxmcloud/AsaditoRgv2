package com.appasadito.AsaditoRg.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CorreoPresupuestoTests {
    @Test void enviaSoloAlTitularConImporteYComercio() {
        CorreoPresupuesto correo = new CorreoPresupuesto(new ObjectMapper(), "", "avisos@example.org");
        var evento = new PresupuestoCreado(8, "titular@example.org", "La Costa", 350.25);
        var mensaje = correo.mensaje(evento);
        assertEquals(List.of("titular@example.org"), mensaje.get("to"));
        assertTrue(mensaje.get("subject").toString().contains("8"));
        assertTrue(mensaje.get("text").toString().contains("La Costa"));
        assertTrue(mensaje.get("text").toString().contains("350,25"));
        assertDoesNotThrow(() -> correo.enviar(evento));
    }
}
