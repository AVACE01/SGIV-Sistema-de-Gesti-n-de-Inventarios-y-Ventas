package com.examen.Proyecto2No.controller;

import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.security.RequierePermiso;
import com.examen.Proyecto2No.service.TiposService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tipos")
public class TiposController {

    @Autowired
    private TiposService service;

    @RequierePermiso("tipos:ver")
    @GetMapping
    public List<TipoResponse> listar() {
        return service.listar();
    }

    @RequierePermiso("tipos:ver")
    @GetMapping(path = {"/{id}"})
    public TipoResponse listarId(@PathVariable("id") int id) {
        return service.listarId(id);
    }

    @RequierePermiso("tipos:crear")
    @PostMapping
    public TipoResponse agregar(@Valid @RequestBody TipoRequest tipo) {
        return service.add(tipo);
    }

    @RequierePermiso("tipos:eliminar")
    @DeleteMapping(path = {"/{id}"})
    public TipoResponse eliminar(@PathVariable("id") int id) {
        return service.delete(id);
    }

    @RequierePermiso("tipos:editar")
    @PutMapping(path = {"/{id}"})
    public TipoResponse editar(@Valid @RequestBody TipoRequest tipo, @PathVariable("id") int id) {
        return service.edit(id, tipo);
    }
}
