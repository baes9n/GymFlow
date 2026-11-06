package com.gymflow.api.model;
import jakarta.persistence.*;
@Entity @Table(name="comida_plan")
public class ComidaPlan {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="plan_id") private PlanAlimentario plan;
 @Column(nullable=false) private int dia;
 @Column(nullable=false,length=20) private String momento;
 @Column(nullable=false,length=500) private String descripcion;
 public Long getId(){return id;}public PlanAlimentario getPlan(){return plan;}public void setPlan(PlanAlimentario v){plan=v;}
 public int getDia(){return dia;}public void setDia(int v){dia=v;}
 public String getMomento(){return momento;}public void setMomento(String v){momento=v;}
 public String getDescripcion(){return descripcion;}public void setDescripcion(String v){descripcion=v;}
}
