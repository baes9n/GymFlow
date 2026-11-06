package com.gymflow.api.model;

import jakarta.persistence.*;

@Entity
@Table(name="notificacion_preferencia")
public class NotificacionPreferencia {
 @Id @Column(name="usuario_id") private Long usuarioId;
 @Column(name="correo_activo",nullable=false) private boolean correoActivo=true;
 @Column(nullable=false) private boolean rutinas=true;
 @Column(nullable=false) private boolean alimentacion=true;
 @Column(nullable=false) private boolean pagos=true;
 @Column(nullable=false) private boolean membresias=true;
 @Column(nullable=false) private boolean entrenadores=true;
 @Column(nullable=false) private boolean citas=true;
 public Long getUsuarioId(){return usuarioId;} public void setUsuarioId(Long v){usuarioId=v;}
 public boolean isCorreoActivo(){return correoActivo;} public void setCorreoActivo(boolean v){correoActivo=v;}
 public boolean isRutinas(){return rutinas;} public void setRutinas(boolean v){rutinas=v;}
 public boolean isAlimentacion(){return alimentacion;} public void setAlimentacion(boolean v){alimentacion=v;}
 public boolean isPagos(){return pagos;} public void setPagos(boolean v){pagos=v;}
 public boolean isMembresias(){return membresias;} public void setMembresias(boolean v){membresias=v;}
 public boolean isEntrenadores(){return entrenadores;} public void setEntrenadores(boolean v){entrenadores=v;}
 public boolean isCitas(){return citas;} public void setCitas(boolean v){citas=v;}
 public boolean permite(String tipo){return switch(tipo){
  case "RUTINAS" -> rutinas; case "ALIMENTACION" -> alimentacion;
  case "PAGOS" -> pagos; case "MEMBRESIAS" -> membresias;
  case "ENTRENADORES" -> entrenadores; case "CITAS" -> citas; default -> false;
 };}
}
