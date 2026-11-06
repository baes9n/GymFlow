package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record MedidaCorporalRequest(
    @DecimalMin("0.01") @DecimalMax("500.00") @Digits(integer=3,fraction=2) BigDecimal pesoKg,
    @DecimalMin("0.01") @DecimalMax("300.00") @Digits(integer=3,fraction=2) BigDecimal alturaCm,
    @DecimalMin("0.01") @DecimalMax("300.00") @Digits(integer=3,fraction=2) BigDecimal cinturaCm,
    @Size(max=500) String observacion
) {}
