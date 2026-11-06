package com.gymflow.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Las entradas las registra el personal autorizado, no el propio cliente. */
public record RegistrarAsistenciaRequest(@NotNull @Positive Long clienteId) {}
