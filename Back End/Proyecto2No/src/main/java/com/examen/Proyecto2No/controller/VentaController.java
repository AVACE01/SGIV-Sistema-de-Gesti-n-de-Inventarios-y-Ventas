package com.examen.Proyecto2No.controller;

import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.security.RequierePermiso;
import com.examen.Proyecto2No.service.VentaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ventas")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @RequierePermiso("ventas:ver")
    @GetMapping
    public List<VentaResponse> listar() {
        return ventaService.listarVentas();
    }

    @RequierePermiso("ventas:ver")
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable("id") Integer id) {
        return ventaService.obtenerPorId(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // La matriz RBAC vigente solo define "ventas:ver" para el módulo de ventas,
    // por lo que esa clave cubre también el registro y la eliminación de ventas.
    @RequierePermiso("ventas:ver")
    @PostMapping
    public ResponseEntity<?> registrar(@Valid @RequestBody VentaRequest request) {
        VentaResponse nuevaVenta = ventaService.registrarVenta(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevaVenta);
    }

    @RequierePermiso("ventas:ver")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable("id") Integer id) {
        try {
            ventaService.eliminarVenta(id);
            return ResponseEntity.ok(new MensajeResponse("Venta eliminada exitosamente y stock restaurado."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new MensajeResponse(e.getMessage()));
        }
    }
}
