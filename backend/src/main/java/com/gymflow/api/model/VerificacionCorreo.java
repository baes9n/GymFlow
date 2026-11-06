package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="verificacion_correo")
public class VerificacionCorreo {
 @Id @Column(name="usuario_id") private Long usuarioId;
 @Column(name="token_hash",nullable=false,length=64) private String tokenHash;
 @Column(name="expira_en",nullable=false) private OffsetDateTime expiraEn;
 @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn;
 @Column(name="ventana_inicio",nullable=false) private OffsetDateTime ventanaInicio;
 @Column(name="envios_ventana",nullable=false) private int enviosVentana;
 public Long getUsuarioId(){return usuarioId;}public void setUsuarioId(Long v){usuarioId=v;}
 public String getTokenHash(){return tokenHash;}public void setTokenHash(String v){tokenHash=v;}
 public OffsetDateTime getExpiraEn(){return expiraEn;}public void setExpiraEn(OffsetDateTime v){expiraEn=v;}
 public OffsetDateTime getCreadoEn(){return creadoEn;}public void setCreadoEn(OffsetDateTime v){creadoEn=v;}
 public OffsetDateTime getVentanaInicio(){return ventanaInicio;}public void setVentanaInicio(OffsetDateTime v){ventanaInicio=v;}
 public int getEnviosVentana(){return enviosVentana;}public void setEnviosVentana(int v){enviosVentana=v;}
}
