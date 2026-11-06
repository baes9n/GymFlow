package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record AsignarRutinaRequest(@NotNull @Positive Long clienteId) {}
