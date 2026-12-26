package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ResetPasswordRequest(
        @Size(max = 100, message = "La contraseña no puede superar 100 caracteres")
        String nuevaPassword
) {
}
