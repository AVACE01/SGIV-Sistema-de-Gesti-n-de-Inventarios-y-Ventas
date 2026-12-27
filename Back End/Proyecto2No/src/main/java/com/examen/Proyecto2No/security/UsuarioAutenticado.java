package com.examen.Proyecto2No.security;

import java.security.Principal;
import java.util.Set;

/**
 * Principal tipado publicado en el {@code SecurityContext} tras validar el JWT
 * (ADR-0014). Implementa {@link Principal} devolviendo {@code username} en
 * {@link #getName()} para compatibilidad con Spring Security.
 */
public record UsuarioAutenticado(
        Integer id,
        String username,
        Integer tenantId,
        String rol,
        Set<String> permisos
) implements Principal {

    public UsuarioAutenticado {
        permisos = permisos == null ? Set.of() : Set.copyOf(permisos);
    }

    @Override
    public String getName() {
        return username;
    }

    public boolean tienePermiso(String permiso) {
        if (permiso == null || permiso.isBlank()) {
            return false;
        }
        return permisos.stream().anyMatch(p -> p != null && p.equalsIgnoreCase(permiso));
    }
}
