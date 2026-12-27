package com.examen.Proyecto2No.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Representa un tenant (negocio) independiente dentro de SGIV (ADR-0014).
 * Relación con soft delete (ADR-0015):
 * - activo = false y deletedAt == null: suspensión operativa reversible.
 * - deletedAt != null: baja lógica (implica activo = false).
 */
@Entity
@Table(name = "negocios")
public class Negocio extends AuditableEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "nombre", length = 120, nullable = false, unique = true)
    private String nombre;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    public Negocio() {
    }

    public Negocio(String nombre) {
        this.nombre = nombre;
        this.activo = true;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    public boolean isOperativo() {
        return Boolean.TRUE.equals(activo) && !isEliminado();
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : System.identityHashCode(this);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Negocio other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public String toString() {
        return "Negocio[id=" + id + ", nombre=" + nombre + ", activo=" + activo + "]";
    }
}
