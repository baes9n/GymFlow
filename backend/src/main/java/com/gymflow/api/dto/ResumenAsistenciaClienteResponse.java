package com.gymflow.api.dto;

import java.time.OffsetDateTime;

public record ResumenAsistenciaClienteResponse(long totalAsistencias,
        long asistenciasEsteMes, OffsetDateTime ultimaAsistencia,
        String zonaHoraria) {}
