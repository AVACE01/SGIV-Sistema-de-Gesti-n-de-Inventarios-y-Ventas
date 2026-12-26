package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VentaDetalleRequest(
        @NotNull(message = "ID de producto inválido.")
        Integer idProducto,
        @NotNull(message = "La cantidad es obligatoria.")
        @Positive(message = "La cantidad debe ser mayor a cero.")
        Integer cantidad,
        Double precio
) {
}
