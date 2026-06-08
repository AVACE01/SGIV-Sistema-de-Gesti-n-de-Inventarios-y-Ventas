/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.examen.Proyecto2No.controller;

import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.service.ProductosService;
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
@RequestMapping("/productos")
public class ProductosController {

    @Autowired
    private ProductosService service;

    @GetMapping
    public List<Productos> listar() {
        return service.listar();
    }

    @PostMapping
    public Productos agregar(@RequestBody Productos p) {
        return service.add(p);
    }

    @GetMapping(path = {"/{id}"})
    public Productos listarId(@PathVariable("id") int id) {
        return service.listarId(id);
    }


    @PutMapping(path = {"/{id}"})
    public Productos editar(@RequestBody Productos p, @PathVariable("id") int id) {
        p.setIdProducto(id); 
        return service.edit(p);
    }

    @DeleteMapping(path = {"/{id}"})
    public Productos eliminar(@PathVariable("id") int id) {
        return service.delete(id);
    }

}
