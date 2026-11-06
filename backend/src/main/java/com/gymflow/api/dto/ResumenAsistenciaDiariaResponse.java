package com.gymflow.api.dto;

import java.time.LocalDate;

public record ResumenAsistenciaDiariaResponse(LocalDate fecha,
        long ingresosRegistrados, String zonaHoraria) {}
