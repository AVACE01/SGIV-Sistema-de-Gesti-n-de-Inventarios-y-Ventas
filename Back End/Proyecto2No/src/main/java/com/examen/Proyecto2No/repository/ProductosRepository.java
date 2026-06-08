/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Productos;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

/**
 *
 * @author jefem
 */
public interface ProductosRepository extends Repository<Productos, Integer>{
    // CORRECCIÓN: Agregamos la 'd' para que diga findAll()
    List<Productos> findAll(); 
    Optional<Productos> findById(int idProducto);
    Productos save(Productos p);
    void delete(Productos p);
    
     
}
