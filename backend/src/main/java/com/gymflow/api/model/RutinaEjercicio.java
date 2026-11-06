package com.gymflow.api.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="rutina_ejercicio",uniqueConstraints=@UniqueConstraint(name="uq_rutina_ejercicio_orden",columnNames={"rutina_id","orden"}))
public class RutinaEjercicio {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rutina_id",nullable=false) private Rutina rutina;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="ejercicio_id",nullable=false) private Ejercicio ejercicio;
    @Column(nullable=false) private int orden;
    @Column(name="series_objetivo",nullable=false) private int seriesObjetivo;
    @Column(name="reps_objetivo",nullable=false) private int repsObjetivo;
    @Column(name="descanso_seg",nullable=false) private int descansoSeg=60;
    @Column(name="carga_objetivo_kg",precision=7,scale=2) private BigDecimal cargaObjetivoKg;
    @Column(length=800) private String notas;
    public Long getId(){return id;}
    public Rutina getRutina(){return rutina;}
    public void setRutina(Rutina v){rutina=v;}
    public Ejercicio getEjercicio(){return ejercicio;}
    public void setEjercicio(Ejercicio v){ejercicio=v;}
    public int getOrden(){return orden;}
    public void setOrden(int v){orden=v;}
    public int getSeriesObjetivo(){return seriesObjetivo;}
    public void setSeriesObjetivo(int v){seriesObjetivo=v;}
    public int getRepsObjetivo(){return repsObjetivo;}
    public void setRepsObjetivo(int v){repsObjetivo=v;}
    public int getDescansoSeg(){return descansoSeg;}
    public void setDescansoSeg(int v){descansoSeg=v;}
    public BigDecimal getCargaObjetivoKg(){return cargaObjetivoKg;}
    public void setCargaObjetivoKg(BigDecimal v){cargaObjetivoKg=v;}
    public String getNotas(){return notas;}
    public void setNotas(String v){notas=v;}
}
