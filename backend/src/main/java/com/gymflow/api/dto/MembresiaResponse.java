package com.gymflow.api.dto;

import com.gymflow.api.model.Membresia;
import com.gymflow.api.model.enums.EstadoMembresia;
import com.gymflow.api.model.enums.NivelMembresia;
import java.time.OffsetDateTime;

public record MembresiaResponse(Long id, Long clienteId, Long planId,
        String planNombre, EstadoMembresia estado, OffsetDateTime inicioEn,
        OffsetDateTime venceEn, NivelMembresia nivelContratado) {
    public static MembresiaResponse de(Membresia m, OffsetDateTime ahora) {
        EstadoMembresia efectivo = m.getEstado();
        if (efectivo == EstadoMembresia.ACTIVA && !m.getVenceEn().isAfter(ahora)) {
            efectivo = EstadoMembresia.VENCIDA;
        }
        return new MembresiaResponse(m.getId(), m.getCliente().getId(),
                m.getPlan().getId(), m.getPlan().getNombre(),
                efectivo, m.getInicioEn(), m.getVenceEn(), m.getNivelContratado());
    }
}
