package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RestablecerPasswordRequest(
        @NotBlank(message = "Todos los campos son obligatorios.")
        String contacto,
        @NotBlank(message = "Todos los campos son obligatorios.")
        String codigo,
        @NotBlank(message = "Todos los campos son obligatorios.")
        @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
        String nuevaPassword
) {
}
