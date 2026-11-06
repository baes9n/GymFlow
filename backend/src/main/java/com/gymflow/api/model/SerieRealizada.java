package com.gymflow.api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Entity @Table(name="serie_realizada", uniqueConstraints = @UniqueConstraint(
    name="uq_serie_sesion_ejercicio_numero", columnNames={"sesion_id","rutina_ejercicio_id","numero_serie"}))
public class SerieRealizada {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="sesion_id",nullable=false) private Sesion sesion;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="rutina_ejercicio_id",nullable=false) private RutinaEjercicio rutinaEjercicio;
    @Column(name="numero_serie",nullable=false) private int numeroSerie;
    @Column(nullable=false) private int repeticiones;
    @Column(name="carga_kg",nullable=false,precision=7,scale=2) private BigDecimal cargaKg;
    @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn;
    @PrePersist void crear(){if(creadoEn==null) creadoEn=OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);}
    public Long getId(){return id;}
    public Sesion getSesion(){return sesion;}
    public void setSesion(Sesion v){sesion=v;}
    public RutinaEjercicio getRutinaEjercicio(){return rutinaEjercicio;}
    public void setRutinaEjercicio(RutinaEjercicio v){rutinaEjercicio=v;}
    public int getNumeroSerie(){return numeroSerie;}
    public void setNumeroSerie(int v){numeroSerie=v;}
    public int getRepeticiones(){return repeticiones;}
    public void setRepeticiones(int v){repeticiones=v;}
    public BigDecimal getCargaKg(){return cargaKg;}
    public void setCargaKg(BigDecimal v){cargaKg=v;}
    public OffsetDateTime getCreadoEn(){return creadoEn;}
}
