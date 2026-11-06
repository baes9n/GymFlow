package com.gymflow.api.model;
import jakarta.persistence.*;
@Entity @Table(name="sesion_excepcion")
public class SesionExcepcion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sesion_id",nullable=false) private Sesion sesion;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rutina_ejercicio_id",nullable=false) private RutinaEjercicio rutinaEjercicio;
    @Column(nullable=false,length=500) private String nota;
    public Long getId(){return id;}
    public Sesion getSesion(){return sesion;} public void setSesion(Sesion s){sesion=s;}
    public RutinaEjercicio getRutinaEjercicio(){return rutinaEjercicio;}
    public void setRutinaEjercicio(RutinaEjercicio r){rutinaEjercicio=r;}
    public String getNota(){return nota;} public void setNota(String n){nota=n;}
}
