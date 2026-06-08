/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.repository.ProductosRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 *
 * @author jefem
 */
@Service
public class ProductosServiceImp implements ProductosService {

    @Autowired
    private ProductosRepository repositorio;

    @Override
    public List<Productos> listar() {
        return repositorio.findAll();
    }

    @Override
    public Productos listarId(int id) {
        return repositorio.findById(id).orElse(null);
    }

    @Override
    public Productos add(Productos p) {
        return repositorio.save(p);
    }

    @Override
    public Productos edit(Productos p) {
        return repositorio.save(p);
    }

    @Override
    public Productos delete(int id) {
        Productos p = repositorio.findById(id).orElse(null);
        if (p != null) {
            repositorio.delete(p);
        }
        return p;
    }

}
