package com.gymflow.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/** Solo se guarda el SHA-256 del token, nunca el token enviado por correo. */
@Entity
@Table(name = "recuperacion_password")
public class RecuperacionPassword {
    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expira_en", nullable = false)
    private OffsetDateTime expiraEn;

    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "ventana_inicio", nullable = false)
    private OffsetDateTime ventanaInicio;

    @Column(name = "envios_ventana", nullable = false)
    private int enviosVentana;

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public OffsetDateTime getExpiraEn() { return expiraEn; }
    public void setExpiraEn(OffsetDateTime expiraEn) { this.expiraEn = expiraEn; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }
    public OffsetDateTime getVentanaInicio() { return ventanaInicio; }
    public void setVentanaInicio(OffsetDateTime ventanaInicio) { this.ventanaInicio = ventanaInicio; }
    public int getEnviosVentana() { return enviosVentana; }
    public void setEnviosVentana(int enviosVentana) { this.enviosVentana = enviosVentana; }
}
