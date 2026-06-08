/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Tipos;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

/**
 *
 * @author jefem
 */
public interface TiposRepository extends Repository<Tipos, Integer> {

    List<Tipos> findAll();

    Optional<Tipos> findById(int idProducto);

    Tipos save(Tipos t);

    void delete(Tipos t);
}
