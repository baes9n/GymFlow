package com.gymflow.api.dto;
import com.gymflow.api.model.Rutina;
import java.time.OffsetDateTime;
import java.util.List;
public record RutinaResponse(Long id,Long entrenadorId,String nombre,String descripcion,boolean activa,
    OffsetDateTime creadoEn,List<RutinaEjercicioResponse> ejercicios) {
    public static RutinaResponse de(Rutina r){return new RutinaResponse(r.getId(),r.getEntrenador().getId(),
        r.getNombre(),r.getDescripcion(),r.isActiva(),r.getCreadoEn(),
        r.getEjercicios().stream().map(RutinaEjercicioResponse::de).toList());}
}
