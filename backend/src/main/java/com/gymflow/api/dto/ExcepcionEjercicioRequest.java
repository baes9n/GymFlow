package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record ExcepcionEjercicioRequest(@NotNull Long rutinaEjercicioId,
    @NotBlank @Size(min=5,max=500) String nota) {}
