package com.gymflow.api.dto;

import com.gymflow.api.model.Pago;
import com.gymflow.api.model.enums.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PagoResponse(Long id, Long clienteId, Long planId,
    String planNombre, Long membresiaId, String referencia,
    BigDecimal importeUsd, EstadoPago estado, EscenarioPago escenario,
    String entorno, OffsetDateTime creadoEn, OffsetDateTime procesadoEn,
    MetodoPago metodoPago, String tarjetaUltimos4, Long cajeroId,
    BigDecimal recibidoUsd, BigDecimal cambioUsd, String observacion,
    Integer periodoMeses, Integer diasContratados, NivelMembresia nivelSnapshot,
    String tipoOperacion, ModalidadCambio modalidadCambio, BigDecimal creditoAplicadoUsd,
    BigDecimal costoMejoraUsd, BigDecimal costoExtensionUsd, OffsetDateTime venceAntes, OffsetDateTime venceDespues) {
    public static PagoResponse de(Pago p) {
        return new PagoResponse(p.getId(), p.getCliente().getId(), p.getPlan().getId(),
            (p.getPlanNombreSnapshot()==null?p.getPlan().getNombre():p.getPlanNombreSnapshot()), p.getMembresia() == null ? null : p.getMembresia().getId(),
            p.getReferencia(), p.getImporteUsd(), p.getEstado(), p.getEscenario(),
            p.getEntorno(), p.getCreadoEn(), p.getProcesadoEn(), p.getMetodoPago(),
            p.getTarjetaUltimos4(), p.getCajero() == null ? null : p.getCajero().getId(),
            p.getRecibidoUsd(), p.getCambioUsd(), p.getObservacion(),
            p.getPeriodoMeses(), p.getDiasContratados(), p.getNivelSnapshot(),
            p.getTipoOperacion(),p.getModalidadCambio(),p.getCreditoAplicadoUsd(),
            p.getCostoMejoraUsd(),p.getCostoExtensionUsd(),p.getVenceAntes(),p.getVenceDespues());
    }
}
