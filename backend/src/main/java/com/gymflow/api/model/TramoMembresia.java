package com.gymflow.api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Valor económico prepagado de un tramo de cobertura. No reemplaza el historial de pagos. */
@Entity
@Table(name = "tramo_membresia")
public class TramoMembresia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "membresia_id", nullable = false) private Membresia membresia;
    @Column(name = "inicio_en", nullable = false) private OffsetDateTime inicioEn;
    @Column(name = "fin_en", nullable = false) private OffsetDateTime finEn;
    @Column(name = "valor_usd", nullable = false, precision = 12, scale = 4) private BigDecimal valorUsd;
    @Column(name = "periodo_meses", nullable = false) private int periodoMeses;
    public Long getId(){return id;}
    public Membresia getMembresia(){return membresia;}
    public void setMembresia(Membresia m){membresia=m;}
    public OffsetDateTime getInicioEn(){return inicioEn;}
    public void setInicioEn(OffsetDateTime v){inicioEn=v;}
    public OffsetDateTime getFinEn(){return finEn;}
    public void setFinEn(OffsetDateTime v){finEn=v;}
    public BigDecimal getValorUsd(){return valorUsd;}
    public void setValorUsd(BigDecimal v){valorUsd=v;}
    public int getPeriodoMeses(){return periodoMeses;}
    public void setPeriodoMeses(int v){periodoMeses=v;}
}
