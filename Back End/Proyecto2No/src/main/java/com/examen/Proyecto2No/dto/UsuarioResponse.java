package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UsuarioResponse(
        Integer idUsuario,
        @JsonProperty("id_usuario") Integer idUsuarioSnake,
        String username,
        String nombre,
        String correo,
        String telefono,
        @JsonProperty("id_rol") Integer idRol,
        @JsonProperty("rol_nombre") String rolNombre,
        RolResponse rol,
        String estado,
        Boolean requiereCambioPassword
) {
}
