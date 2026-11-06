package com.gymflow.api.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name="notificacion")
public class Notificacion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="usuario_id") private Usuario usuario;
    @Column(nullable=false,length=24) private String tipo;
    @Column(nullable=false,length=140) private String titulo;
    @Column(nullable=false,length=750) private String mensaje;
    @Column(nullable=false,length=220) private String ruta;
    @Column(name="clave_evento",nullable=false,length=170) private String claveEvento;
    @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn=OffsetDateTime.now(ZoneOffset.UTC);
    @Column(name="leida_en") private OffsetDateTime leidaEn;
    @Column(name="oculta_en") private OffsetDateTime ocultaEn;
    @Column(name="email_estado",nullable=false,length=20) private String emailEstado="PENDIENTE";
    @Column(name="email_intentos",nullable=false) private short emailIntentos=0;
    @Column(name="email_proximo_intento") private OffsetDateTime emailProximoIntento=OffsetDateTime.now(ZoneOffset.UTC);
    @Column(name="email_enviado_en") private OffsetDateTime emailEnviadoEn;
    public Long getId(){return id;}
    public Usuario getUsuario(){return usuario;} public void setUsuario(Usuario v){usuario=v;}
    public String getTipo(){return tipo;} public void setTipo(String v){tipo=v;}
    public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
    public String getMensaje(){return mensaje;} public void setMensaje(String v){mensaje=v;}
    public String getRuta(){return ruta;} public void setRuta(String v){ruta=v;}
    public String getClaveEvento(){return claveEvento;} public void setClaveEvento(String v){claveEvento=v;}
    public OffsetDateTime getCreadoEn(){return creadoEn;}
    public OffsetDateTime getLeidaEn(){return leidaEn;} public void setLeidaEn(OffsetDateTime v){leidaEn=v;}
    public OffsetDateTime getOcultaEn(){return ocultaEn;} public void setOcultaEn(OffsetDateTime v){ocultaEn=v;}
    public String getEmailEstado(){return emailEstado;} public void setEmailEstado(String v){emailEstado=v;}
    public short getEmailIntentos(){return emailIntentos;} public void setEmailIntentos(short v){emailIntentos=v;}
    public OffsetDateTime getEmailProximoIntento(){return emailProximoIntento;} public void setEmailProximoIntento(OffsetDateTime v){emailProximoIntento=v;}
    public OffsetDateTime getEmailEnviadoEn(){return emailEnviadoEn;} public void setEmailEnviadoEn(OffsetDateTime v){emailEnviadoEn=v;}
}
