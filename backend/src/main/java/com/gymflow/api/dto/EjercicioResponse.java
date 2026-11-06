package com.gymflow.api.dto;
import com.gymflow.api.model.Ejercicio;
public record EjercicioResponse(Long id,String nombre,String descripcion,String grupoMuscular,
    String equipo,Long creadoPorId,boolean activo,String videoUrl){
    public static EjercicioResponse de(Ejercicio e){return new EjercicioResponse(e.getId(),e.getNombre(),e.getDescripcion(),
        e.getGrupoMuscular(),e.getEquipo(),e.getCreadoPor()==null?null:e.getCreadoPor().getId(),e.isActivo(),e.getVideoUrl());}
}
