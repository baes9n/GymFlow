package com.gymflow.api.model;

import com.gymflow.api.model.enums.EscenarioPago;
import com.gymflow.api.model.enums.EstadoPago;
import com.gymflow.api.model.enums.MetodoPago;
import com.gymflow.api.model.enums.ModalidadCambio;
import com.gymflow.api.model.enums.NivelMembresia;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "pago")
public class Pago {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "membresia_id")
    private Membresia membresia;

    @Column(name = "referencia", nullable = false, length = 80, unique = true)
    private String referencia;

    @Column(name = "idempotencia_clave", nullable = false, length = 120, unique = true)
    private String idempotenciaClave;

    @Column(name = "periodo_meses", nullable = false)
    private Integer periodoMeses = 1;
    @Column(name = "dias_contratados", nullable = false)
    private Integer diasContratados = 30;
    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_snapshot", nullable = false, length = 16)
    private NivelMembresia nivelSnapshot = NivelMembresia.PLUS;
    public Integer getPeriodoMeses(){return periodoMeses;}
    public void setPeriodoMeses(Integer v){periodoMeses=v;}
    public Integer getDiasContratados(){return diasContratados;}
    public void setDiasContratados(Integer v){diasContratados=v;}
    public NivelMembresia getNivelSnapshot(){return nivelSnapshot;}
    public void setNivelSnapshot(NivelMembresia v){nivelSnapshot=v;}

    @Column(name="tipo_operacion",length=16) private String tipoOperacion;
    @Enumerated(EnumType.STRING) @Column(name="modalidad_cambio",length=20)
    private ModalidadCambio modalidadCambio;
    @Column(name="credito_aplicado_usd",precision=12,scale=2) private BigDecimal creditoAplicadoUsd;
    @Column(name="costo_mejora_usd",precision=12,scale=2) private BigDecimal costoMejoraUsd;
    @Column(name="costo_extension_usd",precision=12,scale=2) private BigDecimal costoExtensionUsd;
    @Column(name="vence_antes") private OffsetDateTime venceAntes;
    @Column(name="vence_despues") private OffsetDateTime venceDespues;
    public String getTipoOperacion(){return tipoOperacion;}
    public void setTipoOperacion(String v){tipoOperacion=v;}
    public ModalidadCambio getModalidadCambio(){return modalidadCambio;}
    public void setModalidadCambio(ModalidadCambio v){modalidadCambio=v;}
    public BigDecimal getCreditoAplicadoUsd(){return creditoAplicadoUsd;}
    public void setCreditoAplicadoUsd(BigDecimal v){creditoAplicadoUsd=v;}
    public BigDecimal getCostoMejoraUsd(){return costoMejoraUsd;}
    public void setCostoMejoraUsd(BigDecimal v){costoMejoraUsd=v;}
    public BigDecimal getCostoExtensionUsd(){return costoExtensionUsd;}
    public void setCostoExtensionUsd(BigDecimal v){costoExtensionUsd=v;}
    public OffsetDateTime getVenceAntes(){return venceAntes;}
    public void setVenceAntes(OffsetDateTime v){venceAntes=v;}
    public OffsetDateTime getVenceDespues(){return venceDespues;}
    public void setVenceDespues(OffsetDateTime v){venceDespues=v;}

    @Column(name = "importe_usd", nullable = false, precision = 10, scale = 2)
    private BigDecimal importeUsd;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoPago estado = EstadoPago.PENDIENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "escenario", length = 20)
    private EscenarioPago escenario;

    @Column(name = "entorno", nullable = false, length = 12)
    private String entorno = "SIMULADO";

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 24)
    private MetodoPago metodoPago = MetodoPago.SIMULADOR_LEGACY;

    @Column(name = "tarjeta_ultimos4", length = 4)
    private String tarjetaUltimos4;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cajero_id")
    private Usuario cajero;

    @Column(name = "recibido_usd", precision = 10, scale = 2)
    private BigDecimal recibidoUsd;

    @Column(name = "cambio_usd", precision = 10, scale = 2)
    private BigDecimal cambioUsd;

    @Column(name = "observacion", length = 240)
    private String observacion;

    @Column(name="comprador_nombre",length=250) private String compradorNombre;
    @Column(name="comprador_documento",length=30) private String compradorDocumento;
    @Column(name="comprador_direccion",length=280) private String compradorDireccion;
    @Column(name="comprador_ciudad",length=120) private String compradorCiudad;
    @Column(name="emisor_nombre",length=180) private String emisorNombre;
    @Column(name="emisor_razon_social",length=180) private String emisorRazonSocial;
    @Column(name="emisor_ruc",length=13) private String emisorRuc;
    @Column(name="emisor_direccion",length=240) private String emisorDireccion;
    @Column(name="emisor_ciudad",length=120) private String emisorCiudad;
    @Column(name="emisor_telefono",length=30) private String emisorTelefono;
    @Column(name="emisor_correo",length=254) private String emisorCorreo;
    @Column(name="concepto_snapshot",length=140) private String conceptoSnapshot;
    @Column(name="plan_nombre_snapshot",length=100) private String planNombreSnapshot;
    public String getPlanNombreSnapshot(){return planNombreSnapshot;}
    public void setPlanNombreSnapshot(String v){planNombreSnapshot=v;}
    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "procesado_en")
    private OffsetDateTime procesadoEn;

    public String getCompradorNombre(){return compradorNombre;}
    public void setCompradorNombre(String v){compradorNombre=v;}
    public String getCompradorDocumento(){return compradorDocumento;}
    public void setCompradorDocumento(String v){compradorDocumento=v;}
    public String getCompradorDireccion(){return compradorDireccion;}
    public void setCompradorDireccion(String v){compradorDireccion=v;}
    public String getCompradorCiudad(){return compradorCiudad;}
    public void setCompradorCiudad(String v){compradorCiudad=v;}
    public String getEmisorNombre(){return emisorNombre;}
    public void setEmisorNombre(String v){emisorNombre=v;}
    public String getEmisorRazonSocial(){return emisorRazonSocial;}
    public void setEmisorRazonSocial(String v){emisorRazonSocial=v;}
    public String getEmisorRuc(){return emisorRuc;}
    public void setEmisorRuc(String v){emisorRuc=v;}
    public String getEmisorDireccion(){return emisorDireccion;}
    public void setEmisorDireccion(String v){emisorDireccion=v;}
    public String getEmisorCiudad(){return emisorCiudad;}
    public void setEmisorCiudad(String v){emisorCiudad=v;}
    public String getEmisorTelefono(){return emisorTelefono;}
    public void setEmisorTelefono(String v){emisorTelefono=v;}
    public String getEmisorCorreo(){return emisorCorreo;}
    public void setEmisorCorreo(String v){emisorCorreo=v;}
    public String getConceptoSnapshot(){return conceptoSnapshot;}
    public void setConceptoSnapshot(String v){conceptoSnapshot=v;}
    @PrePersist
    void prePersist() {
        if (creadoEn == null) creadoEn = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPago v) { metodoPago = v; }
    public String getTarjetaUltimos4() { return tarjetaUltimos4; }
    public void setTarjetaUltimos4(String v) { tarjetaUltimos4 = v; }
    public Usuario getCajero() { return cajero; }
    public void setCajero(Usuario v) { cajero = v; }
    public BigDecimal getRecibidoUsd() { return recibidoUsd; }
    public void setRecibidoUsd(BigDecimal v) { recibidoUsd = v; }
    public BigDecimal getCambioUsd() { return cambioUsd; }
    public void setCambioUsd(BigDecimal v) { cambioUsd = v; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String v) { observacion = v; }
    public Long getId() { return id; }
    public Usuario getCliente() { return cliente; }
    public void setCliente(Usuario v) { cliente = v; }
    public Plan getPlan() { return plan; }
    public void setPlan(Plan v) { plan = v; }
    public Membresia getMembresia() { return membresia; }
    public void setMembresia(Membresia v) { membresia = v; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String v) { referencia = v; }
    public String getIdempotenciaClave() { return idempotenciaClave; }
    public void setIdempotenciaClave(String v) { idempotenciaClave = v; }
    public BigDecimal getImporteUsd() { return importeUsd; }
    public void setImporteUsd(BigDecimal v) { importeUsd = v; }
    public EstadoPago getEstado() { return estado; }
    public void setEstado(EstadoPago v) { estado = v; }
    public EscenarioPago getEscenario() { return escenario; }
    public void setEscenario(EscenarioPago v) { escenario = v; }
    public String getEntorno() { return entorno; }
    public void setEntorno(String v) { entorno = v; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(OffsetDateTime v) { creadoEn = v; }
    public OffsetDateTime getProcesadoEn() { return procesadoEn; }
    public void setProcesadoEn(OffsetDateTime v) { procesadoEn = v; }
}
