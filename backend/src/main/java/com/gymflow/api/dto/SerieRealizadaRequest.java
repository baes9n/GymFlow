package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record SerieRealizadaRequest(
    @NotNull @Positive Long rutinaEjercicioId,
    @NotNull @Min(1) @Max(100) Integer numeroSerie,
    @NotNull @Min(0) @Max(1000) Integer repeticiones,
    @NotNull @DecimalMin("0.00") @Digits(integer=5,fraction=2) BigDecimal cargaKg
) {}
