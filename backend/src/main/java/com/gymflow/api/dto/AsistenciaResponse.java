package com.gymflow.api.dto;

import com.gymflow.api.model.Asistencia;
import java.time.OffsetDateTime;

public record AsistenciaResponse(Long id, Long clienteId, OffsetDateTime fechaHora,
        String origen, Long registradoPorId, Long terminalId) {
    public static AsistenciaResponse de(Asistencia a) {
        return new AsistenciaResponse(a.getId(), a.getCliente().getId(),
                a.getFechaHora(), a.getOrigen(),
                a.getRegistradoPor() == null ? null : a.getRegistradoPor().getId(),
                a.getTerminal() == null ? null : a.getTerminal().getId());
    }
}
