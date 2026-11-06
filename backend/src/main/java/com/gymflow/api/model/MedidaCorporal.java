package com.gymflow.api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Entity @Table(name="medida_corporal")
public class MedidaCorporal {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="cliente_id",nullable=false) private Usuario cliente;
    @Column(name="peso_kg",precision=6,scale=2) private BigDecimal pesoKg;
    @Column(name="altura_cm",precision=6,scale=2) private BigDecimal alturaCm;
    @Column(name="cintura_cm",precision=6,scale=2) private BigDecimal cinturaCm;
    @Column(length=500) private String observacion;
    @Column(name="registrada_en",nullable=false) private OffsetDateTime registradaEn;
    @PrePersist void crear(){if(registradaEn==null) registradaEn=OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);}
    public Long getId(){return id;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario v){cliente=v;}
    public BigDecimal getPesoKg(){return pesoKg;}
    public void setPesoKg(BigDecimal v){pesoKg=v;}
    public BigDecimal getAlturaCm(){return alturaCm;}
    public void setAlturaCm(BigDecimal v){alturaCm=v;}
    public BigDecimal getCinturaCm(){return cinturaCm;}
    public void setCinturaCm(BigDecimal v){cinturaCm=v;}
    public String getObservacion(){return observacion;}
    public void setObservacion(String v){observacion=v;}
    public OffsetDateTime getRegistradaEn(){return registradaEn;}
}
