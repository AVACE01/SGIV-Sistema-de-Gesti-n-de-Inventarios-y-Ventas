package com.examen.Proyecto2No.dto;

public record VentaDetalleResponse(
        Integer id,
        ProductoResponse producto,
        String nombreProducto,
        Double precio,
        Integer cantidad
) {
    /** Constructor de compatibilidad sin snapshot explícito. */
    public VentaDetalleResponse(
            Integer id,
            ProductoResponse producto,
            Double precio,
            Integer cantidad) {
        this(id, producto, producto != null ? producto.nombre() : null, precio, cantidad);
    }
}
