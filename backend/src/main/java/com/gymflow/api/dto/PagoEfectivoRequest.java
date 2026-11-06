package com.gymflow.api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record PagoEfectivoRequest(
    @NotNull @Positive Long clienteId,
    @NotNull @Positive Long planId,
    @NotNull @DecimalMin("0.00") @Digits(integer=8,fraction=2) BigDecimal recibidoUsd,
    @Size(max=240) String observacion,
    boolean modoPrueba,
    @NotBlank @Pattern(regexp="[A-Za-z0-9][A-Za-z0-9_-]{15,119}") String claveIdempotencia,
    @Min(1) @Max(12) Integer periodoMeses,
    com.gymflow.api.model.enums.ModalidadCambio modalidadCambio,
    @DecimalMin("0.00") @Digits(integer=10,fraction=2) java.math.BigDecimal importeEsperadoUsd
) {
    public PagoEfectivoRequest(Long clienteId, Long planId, BigDecimal recibidoUsd, String observacion, boolean modoPrueba, String claveIdempotencia, Integer periodoMeses){this(clienteId,planId,recibidoUsd,observacion,modoPrueba,claveIdempotencia,periodoMeses,null,null);}
    public PagoEfectivoRequest(Long clienteId, Long planId, BigDecimal recibidoUsd, String observacion, boolean modoPrueba, String claveIdempotencia) { this(clienteId, planId, recibidoUsd, observacion, modoPrueba, claveIdempotencia, null, null, null); }
}
