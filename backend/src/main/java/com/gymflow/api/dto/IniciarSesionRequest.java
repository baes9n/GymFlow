package com.gymflow.api.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record IniciarSesionRequest(@NotNull @Positive Long asignacionRutinaId) {}
