package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
@Entity @Table(name="rutina")
public class Rutina {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="entrenador_id",nullable=false) private Usuario entrenador;
    @Column(nullable=false,length=140) private String nombre;
    @Column(length=1000) private String descripcion;
    @Column(nullable=false) private boolean activa=true;
    @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn;
    @Column(name="actualizado_en",nullable=false) private OffsetDateTime actualizadoEn;
    @OneToMany(mappedBy="rutina",cascade=CascadeType.ALL,orphanRemoval=true)
    @OrderBy("orden ASC") private List<RutinaEjercicio> ejercicios=new ArrayList<>();
    @PrePersist void crear(){OffsetDateTime now=OffsetDateTime.now(ZoneOffset.UTC);if(creadoEn==null)creadoEn=now;actualizadoEn=now;}
    @PreUpdate void actualizar(){actualizadoEn=OffsetDateTime.now(ZoneOffset.UTC);}
    public Long getId(){return id;}
    public Usuario getEntrenador(){return entrenador;}
    public void setEntrenador(Usuario v){entrenador=v;}
    public String getNombre(){return nombre;}
    public void setNombre(String v){nombre=v;}
    public String getDescripcion(){return descripcion;}
    public void setDescripcion(String v){descripcion=v;}
    public boolean isActiva(){return activa;}
    public void setActiva(boolean v){activa=v;}
    public OffsetDateTime getCreadoEn(){return creadoEn;}
    public OffsetDateTime getActualizadoEn(){return actualizadoEn;}
    public List<RutinaEjercicio> getEjercicios(){return ejercicios;}
}
