/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.entity.Tipos;
import java.util.List;

/**
 *
 * @author jefem
 */
public interface TiposService {

    List<Tipos> listar();

    Tipos listarId(int id);

    Tipos add(Tipos Tipo);  

    Tipos edit(Tipos Tipo); 

    public Tipos delete(int id);
}
