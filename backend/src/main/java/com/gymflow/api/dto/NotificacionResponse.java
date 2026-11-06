package com.gymflow.api.dto;
import com.gymflow.api.model.Notificacion;
import java.time.OffsetDateTime;
public record NotificacionResponse(Long id,String tipo,String titulo,String mensaje,String ruta,
  OffsetDateTime creadoEn,OffsetDateTime leidaEn,String emailEstado){
 public static NotificacionResponse de(Notificacion n){return new NotificacionResponse(
  n.getId(),n.getTipo(),n.getTitulo(),n.getMensaje(),n.getRuta(),n.getCreadoEn(),n.getLeidaEn(),n.getEmailEstado());}
}
