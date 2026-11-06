package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
@Entity @Table(name="ejercicio")
public class Ejercicio {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=140) private String nombre;
    @Column(columnDefinition="text") private String descripcion;
    @Column(name="grupo_muscular",nullable=false,length=60) private String grupoMuscular;
    @Column(length=100) private String equipo;
    @Column(name="video_url",length=400) private String videoUrl;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="creado_por") private Usuario creadoPor;
    @Column(nullable=false) private boolean activo=true;
    @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn;
    @PrePersist void crear(){if(creadoEn==null) creadoEn=OffsetDateTime.now(ZoneOffset.UTC);}
    public Long getId(){return id;}
    public String getNombre(){return nombre;}
    public void setNombre(String v){nombre=v;}
    public String getDescripcion(){return descripcion;}
    public void setDescripcion(String v){descripcion=v;}
    public String getGrupoMuscular(){return grupoMuscular;}
    public void setGrupoMuscular(String v){grupoMuscular=v;}
    public String getEquipo(){return equipo;}
    public void setEquipo(String v){equipo=v;}
    public String getVideoUrl(){return videoUrl;}
    public void setVideoUrl(String v){videoUrl=v;}
    public Usuario getCreadoPor(){return creadoPor;}
    public void setCreadoPor(Usuario v){creadoPor=v;}
    public boolean isActivo(){return activo;}
    public void setActivo(boolean v){activo=v;}
    public OffsetDateTime getCreadoEn(){return creadoEn;}
}
