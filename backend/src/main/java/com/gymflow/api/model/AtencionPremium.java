package com.gymflow.api.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name="atencion_premium")
public class AtencionPremium {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id") private Usuario cliente;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id") private Usuario entrenador;
 @Column(name="tipo",nullable=false,length=20) private String tipo;
 @Column(name="estado",nullable=false,length=20) private String estado;
 @Column(name="fecha",nullable=false) private OffsetDateTime fecha;
 @Column(name="notas",length=1200) private String notas;
 @Column(name="creado_en",nullable=false) private OffsetDateTime creadoEn=OffsetDateTime.now(ZoneOffset.UTC);
 public Long getId(){return id;} public Usuario getCliente(){return cliente;} public void setCliente(Usuario v){cliente=v;}
 public Usuario getEntrenador(){return entrenador;} public void setEntrenador(Usuario v){entrenador=v;}
 public String getTipo(){return tipo;}public void setTipo(String v){tipo=v;}
 public String getEstado(){return estado;}public void setEstado(String v){estado=v;}
 public OffsetDateTime getFecha(){return fecha;}public void setFecha(OffsetDateTime v){fecha=v;}
 public String getNotas(){return notas;}public void setNotas(String v){notas=v;}
 public OffsetDateTime getCreadoEn(){return creadoEn;}
}
