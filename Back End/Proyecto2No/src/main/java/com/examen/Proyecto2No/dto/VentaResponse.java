package com.examen.Proyecto2No.dto;

import java.time.LocalDateTime;
import java.util.List;

public record VentaResponse(
        Integer id,
        UsuarioResponse usuario,
        LocalDateTime fechaRegistro,
        Double total,
        List<VentaDetalleResponse> detalles
) {
}
