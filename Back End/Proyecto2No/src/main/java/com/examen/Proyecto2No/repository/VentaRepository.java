package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Venta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Integer> {
    List<Venta> findAllByOrderByFechaRegistroDesc();
}

