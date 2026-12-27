package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Negocio;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NegocioRepository extends JpaRepository<Negocio, Integer> {
    Optional<Negocio> findByNombre(String nombre);

    Optional<Negocio> findFirstByOrderByIdAsc();
}
