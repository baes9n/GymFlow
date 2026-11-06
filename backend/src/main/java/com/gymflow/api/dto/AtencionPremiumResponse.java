package com.gymflow.api.dto;
import com.gymflow.api.model.AtencionPremium;
import java.time.OffsetDateTime;
public record AtencionPremiumResponse(Long id,Long clienteId,Long entrenadorId,
 String entrenadorNombre,String tipo,String estado,OffsetDateTime fecha,String notas){
 public static AtencionPremiumResponse de(AtencionPremium a){return new AtencionPremiumResponse(
 a.getId(),a.getCliente().getId(),a.getEntrenador().getId(),
 a.getEntrenador().getNombre()+" "+a.getEntrenador().getApellido(),
 a.getTipo(),a.getEstado(),a.getFecha(),a.getNotas());}
}
