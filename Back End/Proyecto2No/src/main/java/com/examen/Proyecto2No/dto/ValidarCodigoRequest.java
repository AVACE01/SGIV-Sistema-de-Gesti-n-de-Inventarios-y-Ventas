package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ValidarCodigoRequest(
        @NotBlank(message = "Contacto y código son obligatorios.")
        String contacto,
        @NotBlank(message = "Contacto y código son obligatorios.")
        String codigo
) {
}
