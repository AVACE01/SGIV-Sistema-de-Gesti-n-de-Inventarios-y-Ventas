package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Tipos;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio de tipos de producto sin {@code @SQLRestriction} global (ADR-0015).
 */
@Repository
public interface TiposRepository extends JpaRepository<Tipos, Integer> {

    List<Tipos> findAllByTenant_IdAndDeletedAtIsNull(Integer tenantId);

    Optional<Tipos> findByIdTipoAndTenant_IdAndDeletedAtIsNull(Integer idTipo, Integer tenantId);

    /**
     * Consulta histórica: incluye tipos eliminados lógicamente dentro del mismo tenant.
     */
    Optional<Tipos> findByIdTipoAndTenant_Id(Integer idTipo, Integer tenantId);
}
