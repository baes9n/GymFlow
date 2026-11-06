package com.gymflow.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PlanRequest(
        @NotBlank @Size(max = 100) String nombre,
        @Size(max = 800) String descripcion,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal precioUsd,
        @NotNull @Min(1) @Max(3660) Integer duracionDias
) {}
