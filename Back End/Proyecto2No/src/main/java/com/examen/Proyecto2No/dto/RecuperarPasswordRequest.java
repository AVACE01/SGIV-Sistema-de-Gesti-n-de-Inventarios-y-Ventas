package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RecuperarPasswordRequest(
        @NotBlank(message = "El correo o teléfono y la nueva contraseña son obligatorios")
        String contacto,
        @NotBlank(message = "El correo o teléfono y la nueva contraseña son obligatorios")
        @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
        String nuevaPassword
) {
}
