package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoginResponse(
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
        String mensaje,
        String token
) {
    /** Constructor de compatibilidad para mapeos internos sin token (el token lo añade el controlador). */
    public LoginResponse(
            Integer idUsuario,
            Integer idUsuarioSnake,
            String username,
            String nombre,
            String correo,
            String telefono,
            Integer idRol,
            String rolNombre,
            RolResponse rol,
            String estado,
            String mensaje) {
        this(idUsuario, idUsuarioSnake, username, nombre, correo, telefono,
                idRol, rolNombre, rol, estado, mensaje, null);
    }

    public LoginResponse conToken(String nuevoToken) {
        return new LoginResponse(idUsuario, idUsuarioSnake, username, nombre, correo, telefono,
                idRol, rolNombre, rol, estado, mensaje, nuevoToken);
    }
}
