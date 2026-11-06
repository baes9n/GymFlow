package com.gymflow.api.dto;

import com.gymflow.api.model.Plan;
import com.gymflow.api.model.enums.NivelMembresia;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PlanResponse(Long id, String nombre, String descripcion,
        BigDecimal precioUsd, Integer duracionDias, boolean activo,
        OffsetDateTime creadoEn, OffsetDateTime actualizadoEn, NivelMembresia nivel) {
    public static PlanResponse de(Plan p) {
        return new PlanResponse(p.getId(), p.getNombre(), p.getDescripcion(),
                p.getPrecioUsd(), p.getDuracionDias(), p.isActivo(),
                p.getCreadoEn(), p.getActualizadoEn(), p.getNivel());
    }
}
