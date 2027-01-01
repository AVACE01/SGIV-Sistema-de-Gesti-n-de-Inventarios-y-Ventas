package com.examen.Proyecto2No.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.examen.Proyecto2No.dto.VentaDetalleResponse;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.VentaDetalle;
import org.junit.jupiter.api.Test;

class DtoMapperTest {

    @Test
    void ventaDetalleUsaSnapshotNombreProducto() {
        Productos productoRenombrado = new Productos(10, "Nombre Nuevo");
        VentaDetalle detalle = new VentaDetalle(1);
        detalle.setProducto(productoRenombrado);
        detalle.setNombreProducto("Nombre Original Al Vender");
        detalle.setPrecio(25.0);
        detalle.setCantidad(2);

        VentaDetalleResponse response = DtoMapper.toVentaDetalleResponse(detalle);

        assertNotNull(response);
        assertEquals("Nombre Original Al Vender", response.nombreProducto());
        assertEquals(25.0, response.precio());
        assertEquals(2, response.cantidad());
    }

    @Test
    void ventaDetalleUsaNombreDeProductoCuandoSnapshotEstaVacio() {
        Productos producto = new Productos(10, "Cafe Molido");
        VentaDetalle detalle = new VentaDetalle(2);
        detalle.setProducto(producto);
        detalle.setNombreProducto(null);
        detalle.setPrecio(12.5);
        detalle.setCantidad(1);

        VentaDetalleResponse response = DtoMapper.toVentaDetalleResponse(detalle);

        assertEquals("Cafe Molido", response.nombreProducto());
    }
}
