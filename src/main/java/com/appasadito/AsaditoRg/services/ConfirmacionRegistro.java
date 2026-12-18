package com.appasadito.AsaditoRg.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
public class ConfirmacionRegistro {
    private static final String CLAVE = "confirmacionRegistro";
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> bloqueos = new HashMap<>();
    private final CorreoRegistro correo;

    public ConfirmacionRegistro(CorreoRegistro correo) {
        this.correo = correo;
    }

    private static class Desafio {
        final String email, codigo;
        final Instant vencimiento = Instant.now().plusSeconds(600);
        int intentos = 5;

        Desafio(String email, String codigo) {
            this.email = email;
            this.codigo = codigo;
        }

        synchronized boolean consumir(String direccion, String valor) {
            if (intentos <= 0 || !Instant.now().isBefore(vencimiento)) return false;
            intentos--;
            if (!email.equals(direccion) || !codigo.equals(valor)) return false;
            intentos = 0;
            return true;
        }
    }

    private synchronized void limitar(String email, String ip) {
        Instant ahora = Instant.now();
        bloqueos.values().removeIf(fin -> !fin.isAfter(ahora));
        if (bloqueos.containsKey(email) || bloqueos.containsKey(ip) || bloqueos.size() >= 1000)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Esperá un minuto antes de pedir otro código.");
        bloqueos.put(email, ahora.plusSeconds(60));
        bloqueos.put(ip, ahora.plusSeconds(10));
    }

    public void solicitar(String email, String ip, HttpSession sesion) {
        limitar(email, ip);
        String codigo = String.format(Locale.ROOT, "%08d", random.nextInt(100_000_000));
        correo.enviar(email, codigo);
        sesion.setAttribute(CLAVE, new Desafio(email, codigo));
    }

    public void verificar(String email, String codigo, HttpSession sesion) {
        Desafio desafio = (Desafio) sesion.getAttribute(CLAVE);
        if (desafio == null || !desafio.consumir(email, codigo))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Código incorrecto o vencido. Podés pedir otro desde este navegador.");
        sesion.removeAttribute(CLAVE);
    }
}
