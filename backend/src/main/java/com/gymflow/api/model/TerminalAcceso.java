package com.gymflow.api.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name="terminal_acceso")
public class TerminalAcceso {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=100) private String nombre;
    @Column(name="secreto_hash",nullable=false,unique=true,length=64) private String secretoHash;
    @Column(nullable=false) private boolean activa=true;
    @Column(name="creada_en",nullable=false) private OffsetDateTime creadaEn=OffsetDateTime.now(ZoneOffset.UTC);
    @Column(name="revocada_en") private OffsetDateTime revocadaEn;
    @Column(name="ultimo_uso_en") private OffsetDateTime ultimoUsoEn;
    public Long getId(){return id;}
    public String getNombre(){return nombre;}
    public void setNombre(String v){nombre=v;}
    public String getSecretoHash(){return secretoHash;}
    public void setSecretoHash(String v){secretoHash=v;}
    public boolean isActiva(){return activa;}
    public void setActiva(boolean v){activa=v;}
    public OffsetDateTime getCreadaEn(){return creadaEn;}
    public OffsetDateTime getRevocadaEn(){return revocadaEn;}
    public void setRevocadaEn(OffsetDateTime v){revocadaEn=v;}
    public OffsetDateTime getUltimoUsoEn(){return ultimoUsoEn;}
    public void setUltimoUsoEn(OffsetDateTime v){ultimoUsoEn=v;}
}
