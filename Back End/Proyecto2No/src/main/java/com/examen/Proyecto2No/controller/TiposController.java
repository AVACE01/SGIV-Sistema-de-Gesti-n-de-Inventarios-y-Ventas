/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.examen.Proyecto2No.controller;

import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.service.TiposService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * @author jefem
 */
@CrossOrigin(origins = "http://localhost:4200", maxAge = 3600)
@RestController
@RequestMapping("/tipos")
public class TiposController {

    @Autowired
    private TiposService service;

    @GetMapping
    public List<Tipos> listar() {
        return service.listar();
    }

    @GetMapping(path = {"/{id}"})
    public Tipos listarId(@PathVariable("id") int id) {
        return service.listarId(id);
    }

    @PostMapping
    public Tipos agregar(@RequestBody Tipos p) {
        return service.add(p);
    }

    @DeleteMapping(path = {"/{id}"})
    public Tipos eliminar(@PathVariable("id") int id) {
        return service.delete(id);
    }
    
      @PutMapping(path = {"/{id}"})
    public Tipos editar(@RequestBody Tipos p, @PathVariable("id") int id) {
        p.setIdTipo(id); 
        return service.edit(p);
    }
}
