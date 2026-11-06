package com.gymflow.api.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="sesion")
public class Sesion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="cliente_id",nullable=false) private Usuario cliente;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="asignacion_rutina_id",nullable=false) private AsignacionRutina asignacion;
    @Column(name="iniciada_en",nullable=false) private OffsetDateTime iniciadaEn;
    @Column(name="finalizada_en") private OffsetDateTime finalizadaEn;
    @Column(nullable=false,length=20) private String estado="EN_CURSO";
    @Column(length=1000) private String notas;
    @Column(name="modo_registro",nullable=false,length=24) private String modoRegistro="MANUAL";
    @OneToMany(mappedBy="sesion",fetch=FetchType.LAZY)
    @OrderBy("id ASC") private List<SerieRealizada> series=new ArrayList<>();
    @PrePersist void crear() {
        if(iniciadaEn==null) iniciadaEn=OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
    public Long getId(){return id;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario v){cliente=v;}
    public AsignacionRutina getAsignacion(){return asignacion;}
    public void setAsignacion(AsignacionRutina v){asignacion=v;}
    public OffsetDateTime getIniciadaEn(){return iniciadaEn;}
    public void setIniciadaEn(OffsetDateTime v){iniciadaEn=v;}
    public OffsetDateTime getFinalizadaEn(){return finalizadaEn;}
    public void setFinalizadaEn(OffsetDateTime v){finalizadaEn=v;}
    public String getEstado(){return estado;}
    public void setEstado(String v){estado=v;}
    public String getNotas(){return notas;}
    public void setNotas(String v){notas=v;}
    public String getModoRegistro(){return modoRegistro;}
    public void setModoRegistro(String v){modoRegistro=v;}
    public List<SerieRealizada> getSeries(){return series;}
}
