package com.gymflow.api.model;

import com.gymflow.api.model.enums.EstadoUsuario;
import com.gymflow.api.model.enums.RolUsuario;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 120)
    private String apellido;

    @Column(name = "correo", nullable = false, length = 254)
    private String correo;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 20)
    private RolUsuario rol;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoUsuario estado = EstadoUsuario.ACTIVO;

    @Column(name="credencial_version", nullable=false) private int credencialVersion=0;
    @Column(name="foto_token", length=36) private String fotoToken;

    @Column(name="correo_verificado", nullable=false)
    private boolean correoVerificado = true;

    @Column(name="fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "telefono", length = 30)
    private String telefono;
    @Column(name="tipo_documento", length=12) private String tipoDocumento;
    @Column(name="numero_documento", length=20) private String numeroDocumento;
    @Column(name="provincia", length=100) private String provincia;
    @Column(name="ciudad", length=120) private String ciudad;
    @Column(name="direccion", length=240) private String direccion;

    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn;

    public Usuario() {}

    @PrePersist
    void prePersist() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        if (creadoEn == null) creadoEn = ahora;
        actualizadoEn = ahora;
    }

    @PreUpdate
    void preUpdate() { actualizadoEn = OffsetDateTime.now(ZoneOffset.UTC); }

    public int getCredencialVersion(){return credencialVersion;}
    public void invalidarSesiones(){credencialVersion++;}
    public String getFotoToken(){return fotoToken;}
    public void setFotoToken(String v){fotoToken=v;}
    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String v) { nombre = v; }
    public String getApellido() { return apellido; }
    public void setApellido(String v) { apellido = v; }
    public String getCorreo() { return correo; }
    public void setCorreo(String v) { correo = v; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String v) { passwordHash = v; }
    public RolUsuario getRol() { return rol; }
    public void setRol(RolUsuario v) { rol = v; }
    public EstadoUsuario getEstado() { return estado; }
    public void setEstado(EstadoUsuario v) { estado = v; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate v) { fechaNacimiento=v; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String v) { telefono = v; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String v) { tipoDocumento=v; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public void setNumeroDocumento(String v) { numeroDocumento=v; }
    public String getProvincia() { return provincia; }
    public void setProvincia(String v) { provincia=v; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String v) { ciudad=v; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String v) { direccion=v; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public OffsetDateTime getActualizadoEn() { return actualizadoEn; }
    public boolean isActivo() { return estado == EstadoUsuario.ACTIVO; }
    public boolean isCorreoVerificado() { return correoVerificado; }
    public void setCorreoVerificado(boolean v) { correoVerificado = v; }
}
