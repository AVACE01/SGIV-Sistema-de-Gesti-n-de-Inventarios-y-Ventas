package com.examen.Proyecto2No.dto;

public record VentaDetalleResponse(
        Integer id,
        ProductoResponse producto,
        Double precio,
        Integer cantidad
) {
}
