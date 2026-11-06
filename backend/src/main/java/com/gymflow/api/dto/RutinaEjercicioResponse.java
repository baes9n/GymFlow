package com.gymflow.api.dto;
import com.gymflow.api.model.RutinaEjercicio;
import java.math.BigDecimal;
public record RutinaEjercicioResponse(Long id,Long ejercicioId,String nombreEjercicio,String grupoMuscular,
    int orden,int seriesObjetivo,int repsObjetivo,int descansoSeg,BigDecimal cargaObjetivoKg,String notas,String videoUrl){
    public static RutinaEjercicioResponse de(RutinaEjercicio r){return new RutinaEjercicioResponse(
        r.getId(),r.getEjercicio().getId(),r.getEjercicio().getNombre(),r.getEjercicio().getGrupoMuscular(),
        r.getOrden(),r.getSeriesObjetivo(),r.getRepsObjetivo(),r.getDescansoSeg(),r.getCargaObjetivoKg(),r.getNotas(),r.getEjercicio().getVideoUrl());}
}
