package com.mradopciones.backend.configurations;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protección contra fuerza bruta en el login: bloquea una IP después de N intentos
 * fallidos dentro de una ventana de tiempo (por defecto 5 intentos en 5 minutos).
 */
@Component
public class LoginRateLimiter {

    private final int maxIntentos;
    private final long ventanaMs;
    private final Map<String, Deque<Long>> fallos = new ConcurrentHashMap<>();

    public LoginRateLimiter(@Value("${app.login.max-intentos:5}") int maxIntentos,
                            @Value("${app.login.ventana-minutos:5}") long ventanaMinutos) {
        this.maxIntentos = maxIntentos;
        this.ventanaMs = ventanaMinutos * 60_000;
    }

    /** Lanza 429 si la IP ya agotó sus intentos. */
    public void verificar(String ip) {
        Deque<Long> intentos = fallos.get(ip);
        if (intentos == null) return;
        synchronized (intentos) {
            long limite = System.currentTimeMillis() - ventanaMs;
            while (!intentos.isEmpty() && intentos.peekFirst() <= limite) intentos.pollFirst();
            if (intentos.size() >= maxIntentos) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Demasiados intentos. Espera unos minutos e inténtalo de nuevo");
            }
        }
    }

    public void registrarFallo(String ip) {
        Deque<Long> intentos = fallos.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (intentos) {
            intentos.addLast(System.currentTimeMillis());
        }
    }

    public void limpiar(String ip) {
        fallos.remove(ip);
    }
}
