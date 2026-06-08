/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.repository.TiposRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 *
 * @author jefem
 */
@Service
public class TipoServiceImp implements TiposService {
@Autowired
    private TiposRepository repositorio;

    @Override
    public List<Tipos> listar() {
        return repositorio.findAll();
    }

    @Override
    public Tipos listarId(int id) {
        return repositorio.findById(id).orElse(null);
    }

    @Override
    public Tipos add(Tipos t) {
        return repositorio.save(t);
    }

    @Override
    public Tipos edit(Tipos t) {
        return repositorio.save(t);
    }

    @Override
    public Tipos delete(int id) {
        Tipos t = repositorio.findById(id).orElse(null);
        if (t != null) {
            repositorio.delete(t);
        }
        return t;
    }
}
