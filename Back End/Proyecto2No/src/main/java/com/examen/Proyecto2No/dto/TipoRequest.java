package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TipoRequest(
        Integer idTipo,
        @NotBlank(message = "El nombre del tipo es obligatorio")
        @Size(max = 100, message = "El nombre del tipo no puede superar 100 caracteres")
        String nombreTipo
) {
}
