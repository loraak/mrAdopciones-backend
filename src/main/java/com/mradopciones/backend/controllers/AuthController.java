package com.mradopciones.backend.controllers;

import com.mradopciones.backend.configurations.LoginRateLimiter;
import com.mradopciones.backend.configurations.RequiereSesion;
import com.mradopciones.backend.entities.DTOs.*;
import com.mradopciones.backend.entities.Usuario;
import com.mradopciones.backend.services.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;
    private final LoginRateLimiter rateLimiter;

    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> register(@Valid @RequestBody RegistroRequest request) {
        Usuario creado = usuarioService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.from(creado));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String ip = ipCliente(http);
        rateLimiter.verificar(ip);
        try {
            LoginResponse respuesta = usuarioService.login(request);
            rateLimiter.limpiar(ip);
            return respuesta;
        } catch (ResponseStatusException e) {
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                rateLimiter.registrarFallo(ip);
            }
            throw e;
        }
    }

    @RequiereSesion
    @GetMapping("/me")
    public UsuarioResponse me(@RequestAttribute("userId") Long userId) {
        return UsuarioResponse.from(usuarioService.obtenerPorId(userId));
    }

    /** Render está detrás de un proxy: la IP real del cliente viene en X-Forwarded-For. */
    private static String ipCliente(HttpServletRequest http) {
        String xff = http.getHeader("X-Forwarded-For");
        return (xff != null && !xff.isBlank()) ? xff.split(",")[0].trim() : http.getRemoteAddr();
    }
}
