package com.examen.Proyecto2No.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "recuperacion_password")
public class RecuperacionPassword implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", referencedColumnName = "id_usuario", nullable = false)
    private Usuario usuario;

    /**
     * Columna heredada (longitud 10) que conserva un marcador aleatorio no
     * sensible para no romper esquemas existentes. El código real ya no se
     * almacena en claro.
     */
    @Column(name = "codigo_temporal", nullable = false, length = 10)
    private String codigoTemporal;

    /** Hash BCrypt del código de recuperación (ADR-0008). */
    @Column(name = "codigo_hash", length = 100)
    private String codigoHash;

    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @Column(name = "usado", nullable = false)
    private Boolean usado = false;

    /** Intentos fallidos de validación; al llegar a 5 se invalida el código. */
    @Column(name = "intentos")
    private Integer intentos = 0;

    public RecuperacionPassword() {
    }

    public RecuperacionPassword(Usuario usuario, String codigoHash, String codigoTemporal,
            LocalDateTime fechaExpiracion) {
        this.usuario = usuario;
        this.codigoHash = codigoHash;
        this.codigoTemporal = codigoTemporal;
        this.fechaExpiracion = fechaExpiracion;
        this.usado = false;
        this.intentos = 0;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getCodigoTemporal() {
        return codigoTemporal;
    }

    public void setCodigoTemporal(String codigoTemporal) {
        this.codigoTemporal = codigoTemporal;
    }

    public String getCodigoHash() {
        return codigoHash;
    }

    public void setCodigoHash(String codigoHash) {
        this.codigoHash = codigoHash;
    }

    public LocalDateTime getFechaExpiracion() {
        return fechaExpiracion;
    }

    public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
        this.fechaExpiracion = fechaExpiracion;
    }

    public Boolean getUsado() {
        return usado;
    }

    public void setUsado(Boolean usado) {
        this.usado = usado;
    }

    public Integer getIntentos() {
        return intentos;
    }

    public void setIntentos(Integer intentos) {
        this.intentos = intentos;
    }
}
