package com.gymflow.api.model;

import com.gymflow.api.model.enums.EstadoMembresia;
import com.gymflow.api.model.enums.NivelMembresia;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "membresia")
public class Membresia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false, unique = true)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoMembresia estado = EstadoMembresia.ACTIVA;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_contratado", nullable = false, length = 16)
    private NivelMembresia nivelContratado = NivelMembresia.PLUS;
    public NivelMembresia getNivelContratado() { return nivelContratado; }
    public void setNivelContratado(NivelMembresia v) { nivelContratado = v; }

    @Column(name = "inicio_en", nullable = false)
    private OffsetDateTime inicioEn;

    @Column(name = "vence_en", nullable = false)
    private OffsetDateTime venceEn;

    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn;

    @PrePersist
    void crearFecha() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        if (creadoEn == null) creadoEn = ahora;
        actualizadoEn = ahora;
    }
    @PreUpdate
    void actualizarFecha() { actualizadoEn = OffsetDateTime.now(ZoneOffset.UTC); }

    public Long getId() { return id; }
    public Usuario getCliente() { return cliente; }
    public void setCliente(Usuario v) { cliente = v; }
    public Plan getPlan() { return plan; }
    public void setPlan(Plan v) { plan = v; }
    public EstadoMembresia getEstado() { return estado; }
    public void setEstado(EstadoMembresia v) { estado = v; }
    public OffsetDateTime getInicioEn() { return inicioEn; }
    public void setInicioEn(OffsetDateTime v) { inicioEn = v; }
    public OffsetDateTime getVenceEn() { return venceEn; }
    public void setVenceEn(OffsetDateTime v) { venceEn = v; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public OffsetDateTime getActualizadoEn() { return actualizadoEn; }
}
