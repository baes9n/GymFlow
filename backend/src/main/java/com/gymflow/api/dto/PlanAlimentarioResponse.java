package com.gymflow.api.dto;
import com.gymflow.api.model.PlanAlimentario;
import java.time.OffsetDateTime;
import java.util.List;
public record PlanAlimentarioResponse(Long id,Long clienteId,Long entrenadorId,
 String entrenadorNombre,String titulo,String objetivo,String indicaciones,
 boolean activo,OffsetDateTime creadoEn,List<Comida> comidas,OffsetDateTime actualizadoEn) {
 public record Comida(Long id,int dia,String momento,String descripcion){}
 public static PlanAlimentarioResponse de(PlanAlimentario p){
  return new PlanAlimentarioResponse(p.getId(),p.getCliente().getId(),p.getEntrenador().getId(),
   p.getEntrenador().getNombre()+" "+p.getEntrenador().getApellido(),
   p.getTitulo(),p.getObjetivo(),p.getIndicaciones(),p.isActivo(),p.getCreadoEn(),
   p.getComidas().stream().map(x->new Comida(x.getId(),x.getDia(),x.getMomento(),x.getDescripcion())).toList(),p.getActualizadoEn());
 }
}
