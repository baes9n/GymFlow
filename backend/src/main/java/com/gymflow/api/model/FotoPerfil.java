package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="foto_perfil")
public class FotoPerfil {
 @Id @Column(name="usuario_id") private Long usuarioId;
 @Column(nullable=false,length=36) private String token;
 @Column(name="formato",nullable=false,length=20) private String formato;
 @Column(name="contenido",nullable=false,columnDefinition="bytea") private byte[] contenido;
 @Column(name="actualizado_en",nullable=false) private OffsetDateTime actualizadoEn;
 public Long getUsuarioId(){return usuarioId;} public void setUsuarioId(Long x){usuarioId=x;}
 public String getToken(){return token;} public void setToken(String x){token=x;}
 public String getFormato(){return formato;} public void setFormato(String x){formato=x;}
 public byte[] getContenido(){return contenido;} public void setContenido(byte[] x){contenido=x;}
 public OffsetDateTime getActualizadoEn(){return actualizadoEn;} public void setActualizadoEn(OffsetDateTime x){actualizadoEn=x;}
}
