package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VentaRequest(
        @NotNull(message = "El identificador del usuario que registra la venta es requerido.")
        Integer usuarioId,
        @NotEmpty(message = "La venta debe contener al menos un producto.")
        List<@Valid VentaDetalleRequest> detalles
) {
}
