package com.gymflow.api.dto;

import com.gymflow.api.model.enums.EscenarioPago;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// La clave identifica un intento de checkout: repetirla no crea otro pago.
public record PagoSimuladoRequest(
        @NotNull @Positive Long planId,
        @NotNull EscenarioPago escenario,
        @NotBlank @Size(min = 16, max = 120)
        @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]{15,119}") String claveIdempotencia,
        @Min(1) @Max(12) Integer periodoMeses,
    com.gymflow.api.model.enums.ModalidadCambio modalidadCambio,
    @DecimalMin("0.00") @Digits(integer=10,fraction=2) java.math.BigDecimal importeEsperadoUsd
) {
    public PagoSimuladoRequest(Long planId, EscenarioPago escenario, String claveIdempotencia, Integer periodoMeses) {this(planId,escenario,claveIdempotencia,periodoMeses,null,null);}
    public PagoSimuladoRequest(Long planId, EscenarioPago escenario, String claveIdempotencia) { this(planId, escenario, claveIdempotencia, null, null, null); }
}
