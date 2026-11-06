package com.gymflow.api.dto;

import jakarta.validation.Validation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Validaciones del registro rápido (sin datos de facturación). */
class RegistroClienteRequestTest {
    @Test
    void aceptaRegistroConFechaPasadaSinDatosFiscales() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var req = new RegistroClienteRequest("Ana", "Paz", "ana@example.com",
                "claveDePrueba1234", LocalDate.of(2000, 5, 20));
            assertTrue(factory.getValidator().validate(req).isEmpty());
        }
    }

    @Test
    void rechazaFechaFutura() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var req = new RegistroClienteRequest("Ana", "Paz", "ana@example.com",
                "claveDePrueba1234", LocalDate.now().plusDays(2));
            assertFalse(factory.getValidator().validate(req).isEmpty());
        }
    }

    @Test
    void exigeFechaNacimiento() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var req = new RegistroClienteRequest("Ana", "Paz", "ana@example.com",
                "claveDePrueba1234", null);
            assertFalse(factory.getValidator().validate(req).isEmpty());
        }
    }
}
