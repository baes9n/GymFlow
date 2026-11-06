package com.gymflow.api.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
public record ResumenCajaResponse(LocalDate fecha, long totalPagosAprobados,
    long pagosEfectivo, long pagosTarjetaPrueba, BigDecimal totalEfectivoUsd,
    BigDecimal totalTarjetaPruebaUsd, BigDecimal totalGeneralUsd) {}
