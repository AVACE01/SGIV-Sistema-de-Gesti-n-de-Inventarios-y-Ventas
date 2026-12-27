package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Venta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Integer> {

    List<Venta> findAllByOrderByFechaRegistroDesc();

    // Consultas aisladas por tenant (ADR-0014) y soft delete (ADR-0015)
    List<Venta> findAllByTenant_IdAndDeletedAtIsNullOrderByFechaRegistroDesc(Integer tenantId);

    Optional<Venta> findByIdAndTenant_IdAndDeletedAtIsNull(Integer id, Integer tenantId);

    /**
     * Consulta histórica: incluye ventas anuladas lógicamente dentro del mismo
     * tenant (por ejemplo, para comprobar idempotencia al eliminar una venta).
     */
    Optional<Venta> findByIdAndTenant_Id(Integer id, Integer tenantId);
}
