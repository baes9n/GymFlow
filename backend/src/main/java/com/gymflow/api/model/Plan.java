package com.gymflow.api.model;

import jakarta.persistence.*;
import com.gymflow.api.model.enums.NivelMembresia;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "plan")
public class Plan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "descripcion", length = 800)
    private String descripcion;

    @Column(name = "precio_usd", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUsd;

    @Column(name = "duracion_dias", nullable = false)
    private Integer duracionDias;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel", nullable = false, length = 16)
    private NivelMembresia nivel = NivelMembresia.LEGACY;

    public NivelMembresia getNivel() { return nivel; }
    public void setNivel(NivelMembresia v) { nivel = v; }

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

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
    public String getNombre() { return nombre; }
    public void setNombre(String v) { nombre = v; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String v) { descripcion = v; }
    public BigDecimal getPrecioUsd() { return precioUsd; }
    public void setPrecioUsd(BigDecimal v) { precioUsd = v; }
    public Integer getDuracionDias() { return duracionDias; }
    public void setDuracionDias(Integer v) { duracionDias = v; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean v) { activo = v; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public OffsetDateTime getActualizadoEn() { return actualizadoEn; }
}
