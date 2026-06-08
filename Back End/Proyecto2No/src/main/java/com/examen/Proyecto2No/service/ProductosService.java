/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.entity.Productos;
import java.util.List;

/**
 *
 * @author jefem
 */
public interface ProductosService {

   public List<Productos> listar();

   public Productos listarId(int id);

   public Productos add(Productos producto); 

   public Productos edit(Productos producto); 

    public Productos delete(int id);            

}
