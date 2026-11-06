package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record RutinaEjercicioRequest(
    @NotNull @Positive Long ejercicioId,
    @NotNull @Min(1) @Max(1000) Integer orden,
    @NotNull @Min(1) @Max(100) Integer seriesObjetivo,
    @NotNull @Min(1) @Max(1000) Integer repsObjetivo,
    @NotNull @Min(0) @Max(3600) Integer descansoSeg,
    @DecimalMin("0.00") @Digits(integer=5,fraction=2) BigDecimal cargaObjetivoKg,
    @Size(max=800) String notas
) {}
