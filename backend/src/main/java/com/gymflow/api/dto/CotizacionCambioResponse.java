package com.gymflow.api.dto;
import com.gymflow.api.model.enums.ModalidadCambio;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Cotización informativa; el backend vuelve a calcular bajo bloqueo antes de cobrar. */
public record CotizacionCambioResponse(Long planId, String tipoOperacion, ModalidadCambio modalidadCambio,
    int mesesAdicionales, long diasRestantes, int diasAdicionales,
    BigDecimal costoNuevoPeriodoRestanteUsd, BigDecimal creditoAnteriorUsd,
    BigDecimal diferenciaMejoraUsd, BigDecimal periodoAdicionalUsd, BigDecimal totalUsd,
    OffsetDateTime venceAntes, OffsetDateTime venceDespues, boolean creditoEstimado) {}
