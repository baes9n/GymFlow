package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
@Entity @Table(name="configuracion_negocio")
public class ConfiguracionNegocio {
  @Id private Long id=1L;
  @Column(name="nombre_comercial",nullable=false,length=150) private String nombreComercial;
  @Column(name="razon_social",length=180) private String razonSocial;
  @Column(name="ruc",length=13) private String ruc;
  @Column(name="direccion",length=240) private String direccion;
  @Column(name="provincia",length=100) private String provincia;
  @Column(name="ciudad",length=120) private String ciudad;
  @Column(name="telefono",length=30) private String telefono;
  @Column(name="correo",length=254) private String correo;
  @Column(name="actualizado_en",nullable=false) private OffsetDateTime actualizadoEn;
  @PrePersist @PreUpdate void onWrite(){ actualizadoEn=OffsetDateTime.now(ZoneOffset.UTC); }
  public Long getId(){return id;}
  public String getNombreComercial(){return nombreComercial;}
  public void setNombreComercial(String v){nombreComercial=v;}
  public String getRazonSocial(){return razonSocial;}
  public void setRazonSocial(String v){razonSocial=v;}
  public String getRuc(){return ruc;}
  public void setRuc(String v){ruc=v;}
  public String getDireccion(){return direccion;}
  public void setDireccion(String v){direccion=v;}
  public String getProvincia(){return provincia;}
  public void setProvincia(String v){provincia=v;}
  public String getCiudad(){return ciudad;}
  public void setCiudad(String v){ciudad=v;}
  public String getTelefono(){return telefono;}
  public void setTelefono(String v){telefono=v;}
  public String getCorreo(){return correo;}
  public void setCorreo(String v){correo=v;}
  public OffsetDateTime getActualizadoEn(){return actualizadoEn;}
}
