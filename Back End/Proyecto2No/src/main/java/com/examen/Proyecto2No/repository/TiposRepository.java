package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Tipos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TiposRepository extends JpaRepository<Tipos, Integer> {
}
