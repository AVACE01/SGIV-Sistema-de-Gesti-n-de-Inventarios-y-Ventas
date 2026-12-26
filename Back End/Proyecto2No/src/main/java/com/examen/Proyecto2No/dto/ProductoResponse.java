package com.examen.Proyecto2No.dto;

public record ProductoResponse(
        Integer idProducto,
        String nombre,
        Integer cantidad,
        Double precio,
        TipoResponse idTipo
) {
}
