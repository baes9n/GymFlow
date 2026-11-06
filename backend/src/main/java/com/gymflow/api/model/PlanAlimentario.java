package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
@Entity @Table(name="plan_alimentario")
public class PlanAlimentario {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id") private Usuario cliente;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id") private Usuario entrenador;
 @Column(nullable=false,length=120) private String titulo;
 @Column(nullable=false,length=300) private String objetivo;
 @Column(length=1600) private String indicaciones;
 @Column(nullable=false) private boolean activo=true;
 @Column(nullable=false) private boolean oculto=false;
 @Column(name="actualizado_en") private OffsetDateTime actualizadoEn;
 @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn=OffsetDateTime.now(ZoneOffset.UTC);
 @OneToMany(mappedBy="plan",cascade=CascadeType.ALL,orphanRemoval=true)
 @OrderBy("dia ASC,id ASC")
 private List<ComidaPlan> comidas=new ArrayList<>();
 public Long getId(){return id;}public Usuario getCliente(){return cliente;}public void setCliente(Usuario v){cliente=v;}
 public Usuario getEntrenador(){return entrenador;}public void setEntrenador(Usuario v){entrenador=v;}
 public String getTitulo(){return titulo;}public void setTitulo(String v){titulo=v;}
 public String getObjetivo(){return objetivo;}public void setObjetivo(String v){objetivo=v;}
 public String getIndicaciones(){return indicaciones;}public void setIndicaciones(String v){indicaciones=v;}
 public boolean isActivo(){return activo;}public void setActivo(boolean v){activo=v;}
 public boolean isOculto(){return oculto;}public void setOculto(boolean v){oculto=v;}
 public OffsetDateTime getActualizadoEn(){return actualizadoEn;}public void setActualizadoEn(OffsetDateTime v){actualizadoEn=v;}
 public OffsetDateTime getCreadoEn(){return creadoEn;}public List<ComidaPlan> getComidas(){return comidas;}
}
