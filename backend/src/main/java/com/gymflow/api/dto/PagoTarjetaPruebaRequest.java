package com.gymflow.api.dto;

import jakarta.validation.constraints.*;

// EXCLUSIVAMENTE numeros de prueba: jamas use tarjetas reales.
public record PagoTarjetaPruebaRequest(
    @NotNull @Positive Long planId,
    @NotBlank @Pattern(regexp="[0-9]{16}") String numeroPrueba,
    @NotBlank @Size(min=3, max=90) String titular,
    @Min(1) @Max(12) int vencimientoMes,
    @Min(2020) @Max(2100) int vencimientoAnio,
    @NotBlank @Pattern(regexp="[0-9]{3}") String cvvPrueba,
    @NotBlank @Pattern(regexp="[A-Za-z0-9][A-Za-z0-9_-]{15,119}") String claveIdempotencia,
    @Min(1) @Max(12) Integer periodoMeses,
    com.gymflow.api.model.enums.ModalidadCambio modalidadCambio,
    @DecimalMin("0.00") @Digits(integer=10,fraction=2) java.math.BigDecimal importeEsperadoUsd
) {
    public PagoTarjetaPruebaRequest(Long planId, String numeroPrueba, String titular, int vencimientoMes, int vencimientoAnio, String cvvPrueba, String claveIdempotencia, Integer periodoMeses){this(planId,numeroPrueba,titular,vencimientoMes,vencimientoAnio,cvvPrueba,claveIdempotencia,periodoMeses,null,null);}
    public PagoTarjetaPruebaRequest(Long planId, String numeroPrueba, String titular, int vencimientoMes, int vencimientoAnio, String cvvPrueba, String claveIdempotencia) { this(planId, numeroPrueba, titular, vencimientoMes, vencimientoAnio, cvvPrueba, claveIdempotencia, null, null, null); }
}
