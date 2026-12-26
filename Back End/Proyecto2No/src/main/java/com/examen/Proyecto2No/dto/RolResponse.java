package com.examen.Proyecto2No.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record RolResponse(
        Integer idRol,
        @JsonProperty("id_rol") Integer idRolSnake,
        String nombre,
        List<PermisoResponse> permisos
) {
}
