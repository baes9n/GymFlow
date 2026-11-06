package com.gymflow.api.dto;
import com.gymflow.api.model.AsignacionRutina;
import java.time.OffsetDateTime;
public record AsignacionDeportivaResponse(Long id,Long clienteId,Long entrenadorId,String estado,
    OffsetDateTime asignadaEn,RutinaResponse rutina) {
    public static AsignacionDeportivaResponse de(AsignacionRutina a){return new AsignacionDeportivaResponse(
        a.getId(),a.getCliente().getId(),a.getEntrenador().getId(),a.getEstado(),a.getAsignadaEn(),RutinaResponse.de(a.getRutina()));}
}
