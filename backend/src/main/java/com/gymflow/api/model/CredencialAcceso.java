package com.gymflow.api.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name="credencial_acceso")
public class CredencialAcceso {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id",nullable=false) private Usuario cliente;
    @Column(name="token_hash",nullable=false,unique=true,length=64) private String tokenHash;
    @Column(name="creada_en",nullable=false) private OffsetDateTime creadaEn;
    @Column(name="expira_en",nullable=false) private OffsetDateTime expiraEn;
    @Column(name="revocada_en") private OffsetDateTime revocadaEn;
    @Column(name="utilizada_en") private OffsetDateTime utilizadaEn;
    public Long getId(){return id;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario v){cliente=v;}
    public String getTokenHash(){return tokenHash;}
    public void setTokenHash(String v){tokenHash=v;}
    public OffsetDateTime getCreadaEn(){return creadaEn;}
    public void setCreadaEn(OffsetDateTime v){creadaEn=v;}
    public OffsetDateTime getExpiraEn(){return expiraEn;}
    public void setExpiraEn(OffsetDateTime v){expiraEn=v;}
    public OffsetDateTime getRevocadaEn(){return revocadaEn;}
    public OffsetDateTime getUtilizadaEn(){return utilizadaEn;}
    public void setUtilizadaEn(OffsetDateTime v){utilizadaEn=v;}
}
