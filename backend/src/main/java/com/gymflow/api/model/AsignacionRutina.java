package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
@Entity @Table(name="asignacion_rutina")
public class AsignacionRutina {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rutina_id",nullable=false) private Rutina rutina;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id",nullable=false) private Usuario entrenador;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id",nullable=false) private Usuario cliente;
    @Column(nullable=false,length=20) private String estado="ACTIVA";
    @Column(name="asignada_en",nullable=false) private OffsetDateTime asignadaEn;
    @Column(name="termina_en") private OffsetDateTime terminaEn;
    @PrePersist void crear(){if(asignadaEn==null)asignadaEn=OffsetDateTime.now(ZoneOffset.UTC);}
    public Long getId(){return id;}
    public Rutina getRutina(){return rutina;}
    public void setRutina(Rutina v){rutina=v;}
    public Usuario getEntrenador(){return entrenador;}
    public void setEntrenador(Usuario v){entrenador=v;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario v){cliente=v;}
    public String getEstado(){return estado;}
    public void setEstado(String v){estado=v;}
    public OffsetDateTime getAsignadaEn(){return asignadaEn;}
    public OffsetDateTime getTerminaEn(){return terminaEn;}
    public void setTerminaEn(OffsetDateTime v){terminaEn=v;}
}
