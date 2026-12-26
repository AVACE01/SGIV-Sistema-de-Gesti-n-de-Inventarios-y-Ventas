package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SolicitarCodigoRequest(
        @NotBlank(message = "El correo o teléfono es obligatorio.")
        String contacto
) {
}
