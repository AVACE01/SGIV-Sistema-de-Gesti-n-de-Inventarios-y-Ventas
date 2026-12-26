package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsuarioRequest(
        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Size(min = 3, max = 50, message = "El nombre de usuario debe tener entre 3 y 50 caracteres")
        String username,
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
        String password,
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,
        @Email(message = "El correo electrónico no es válido")
        @Size(max = 150, message = "El correo no puede superar 150 caracteres")
        String correo,
        @Size(max = 30, message = "El teléfono no puede superar 30 caracteres")
        String telefono,
        @JsonProperty("id_rol") @JsonAlias("idRol") Integer idRol,
        String estado
) {
}
