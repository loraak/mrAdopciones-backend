package com.mradopciones.backend.configurations;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** SEG | Unitaria | Límite de intentos de login por IP. */
class LoginRateLimiterTest {

    private final LoginRateLimiter rl = new LoginRateLimiter(5, 5);

    @Test
    void bloqueaDespuesDeCincoFallos() {
        for (int i = 0; i < 5; i++) {
            rl.verificar("1.2.3.4");
            rl.registrarFallo("1.2.3.4");
        }
        assertThatThrownBy(() -> rl.verificar("1.2.3.4"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Demasiados intentos");
    }

    @Test
    void loginCorrectoLimpiaElContador() {
        for (int i = 0; i < 5; i++) rl.registrarFallo("1.2.3.4");
        rl.limpiar("1.2.3.4");
        assertThatCode(() -> rl.verificar("1.2.3.4")).doesNotThrowAnyException();
    }

    @Test
    void otraIpNoSeVeAfectada() {
        for (int i = 0; i < 5; i++) rl.registrarFallo("1.2.3.4");
        assertThatCode(() -> rl.verificar("5.6.7.8")).doesNotThrowAnyException();
    }

    @Test
    void losFallosViejosExpiran() {
        LoginRateLimiter sinVentana = new LoginRateLimiter(1, 0);   // ventana de 0 min
        sinVentana.registrarFallo("1.2.3.4");
        assertThatCode(() -> sinVentana.verificar("1.2.3.4")).doesNotThrowAnyException();
    }
}
