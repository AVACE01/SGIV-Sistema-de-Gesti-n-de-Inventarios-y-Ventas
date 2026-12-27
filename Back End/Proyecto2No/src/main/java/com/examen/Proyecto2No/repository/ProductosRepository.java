package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Productos;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio de productos sin {@code @SQLRestriction} global (ADR-0015).
 * Todas las operaciones activas filtran explícitamente por {@code tenantId} y
 * {@code deletedAt IS NULL}; la consulta histórica incluye eliminados pero
 * siempre exige {@code tenantId}.
 */
@Repository
public interface ProductosRepository extends JpaRepository<Productos, Integer> {

    List<Productos> findAllByTenant_IdAndDeletedAtIsNull(Integer tenantId);

    Optional<Productos> findByIdProductoAndTenant_IdAndDeletedAtIsNull(Integer idProducto, Integer tenantId);

    /**
     * Consulta histórica: incluye productos eliminados lógicamente dentro del
     * mismo tenant (para reconstruir ventas pasadas).
     */
    Optional<Productos> findByIdProductoAndTenant_Id(Integer idProducto, Integer tenantId);

    boolean existsByIdTipo_IdTipoAndTenant_IdAndDeletedAtIsNull(Integer idTipo, Integer tenantId);

    long countByIdTipo_IdTipoAndTenant_IdAndDeletedAtIsNull(Integer idTipo, Integer tenantId);
}
