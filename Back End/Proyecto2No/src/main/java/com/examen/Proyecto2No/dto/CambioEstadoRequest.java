package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CambioEstadoRequest(
        @NotBlank(message = "El estado es obligatorio")
        String estado
) {
}
