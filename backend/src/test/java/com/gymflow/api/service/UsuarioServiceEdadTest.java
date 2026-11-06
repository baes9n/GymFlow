package com.gymflow.api.service;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UsuarioServiceEdadTest {
    private static final LocalDate HOY = LocalDate.of(2026, 10, 25);

    @Test
    void impideFechaDeNacimientoDeHoy() {
        assertFalse(UsuarioService.esMayorDeEdad(HOY, HOY));
    }

    @Test
    void impideMenoresAunqueLaFechaSeaPasada() {
        assertFalse(UsuarioService.esMayorDeEdad(HOY.minusDays(1), HOY));
        assertFalse(UsuarioService.esMayorDeEdad(HOY.minusYears(18).plusDays(1), HOY));
    }

    @Test
    void permiteElDiaDelCumpleanosDieciochoYMayores() {
        assertTrue(UsuarioService.esMayorDeEdad(HOY.minusYears(18), HOY));
        assertTrue(UsuarioService.esMayorDeEdad(HOY.minusYears(25), HOY));
    }

    @Test
    void noPermiteFechaAusente() {
        assertFalse(UsuarioService.esMayorDeEdad(null, HOY));
    }
}
