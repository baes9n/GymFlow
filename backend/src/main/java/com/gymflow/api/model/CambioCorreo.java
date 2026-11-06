package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="cambio_correo")
public class CambioCorreo {
 @Id @Column(name="usuario_id") private Long usuarioId;
 @Column(name="correo_nuevo",nullable=false,length=254) private String correoNuevo;
 @Column(name="token_hash",nullable=false,length=64) private String tokenHash;
 @Column(name="expira_en",nullable=false) private OffsetDateTime expiraEn;
 @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn;
 public Long getUsuarioId(){return usuarioId;}public void setUsuarioId(Long v){usuarioId=v;}
 public String getCorreoNuevo(){return correoNuevo;}public void setCorreoNuevo(String v){correoNuevo=v;}
 public String getTokenHash(){return tokenHash;}public void setTokenHash(String v){tokenHash=v;}
 public OffsetDateTime getExpiraEn(){return expiraEn;}public void setExpiraEn(OffsetDateTime v){expiraEn=v;}
 public OffsetDateTime getCreadoEn(){return creadoEn;}public void setCreadoEn(OffsetDateTime v){creadoEn=v;}
}
