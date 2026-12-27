package com.examen.Proyecto2No.controller;

import com.examen.Proyecto2No.dto.ProductoRequest;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.security.RequierePermiso;
import com.examen.Proyecto2No.service.ProductosService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/productos")
public class ProductosController {

    @Autowired
    private ProductosService service;

    @RequierePermiso("productos:ver")
    @GetMapping
    public List<ProductoResponse> listar() {
        return service.listar();
    }

    @RequierePermiso("productos:crear")
    @PostMapping
    public ProductoResponse agregar(@Valid @RequestBody ProductoRequest producto) {
        return service.add(producto);
    }

    @RequierePermiso("productos:ver")
    @GetMapping(path = {"/{id}"})
    public ResponseEntity<ProductoResponse> listarId(@PathVariable("id") int id) {
        ProductoResponse respuesta = service.listarId(id);
        return respuesta != null ? ResponseEntity.ok(respuesta) : ResponseEntity.notFound().build();
    }

    @RequierePermiso("productos:editar")
    @PutMapping(path = {"/{id}"})
    public ResponseEntity<ProductoResponse> editar(@Valid @RequestBody ProductoRequest producto, @PathVariable("id") int id) {
        ProductoResponse respuesta = service.edit(id, producto);
        return respuesta != null ? ResponseEntity.ok(respuesta) : ResponseEntity.notFound().build();
    }

    @RequierePermiso("productos:eliminar")
    @DeleteMapping(path = {"/{id}"})
    public ResponseEntity<ProductoResponse> eliminar(@PathVariable("id") int id) {
        ProductoResponse respuesta = service.delete(id);
        return respuesta != null ? ResponseEntity.ok(respuesta) : ResponseEntity.notFound().build();
    }
}
