package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
@Entity @Table(name="entrenador_cliente",uniqueConstraints=@UniqueConstraint(name="uq_entrenador_cliente",columnNames={"entrenador_id","cliente_id"}))
public class EntrenadorCliente {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id",nullable=false) private Usuario entrenador;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id",nullable=false) private Usuario cliente;
    @Column(nullable=false) private boolean activo=true;
    @Column(name="asignado_en",nullable=false) private OffsetDateTime asignadoEn;
    @Column(name="desasignado_en") private OffsetDateTime desasignadoEn;
    @PrePersist void crear(){ if(asignadoEn==null) asignadoEn=OffsetDateTime.now(ZoneOffset.UTC); }
    public Long getId(){return id;}
    public Usuario getEntrenador(){return entrenador;}
    public void setEntrenador(Usuario v){entrenador=v;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario v){cliente=v;}
    public boolean isActivo(){return activo;}
    public void setActivo(boolean v){activo=v;}
    public OffsetDateTime getAsignadoEn(){return asignadoEn;}
    public void setAsignadoEn(OffsetDateTime v){asignadoEn=v;}
    public OffsetDateTime getDesasignadoEn(){return desasignadoEn;}
    public void setDesasignadoEn(OffsetDateTime v){desasignadoEn=v;}
}
