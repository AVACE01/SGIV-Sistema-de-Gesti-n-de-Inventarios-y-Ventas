package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.VentaDetalle;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * {@link VentaDetalle} hereda el tenant y la auditoría/soft delete de
 * {@code Venta} (ADR-0014, ADR-0015).
 */
@Repository
public interface VentaDetalleRepository extends JpaRepository<VentaDetalle, Integer> {

    List<VentaDetalle> findAllByVenta_IdAndVenta_Tenant_Id(Integer ventaId, Integer tenantId);
}
