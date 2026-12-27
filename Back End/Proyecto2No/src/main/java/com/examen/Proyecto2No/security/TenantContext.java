package com.examen.Proyecto2No.security;

import java.util.Objects;

/**
 * Almacena el {@code tenantId} de la petición HTTP actual en un
 * {@link ThreadLocal} (ADR-0014).
 * <p>
 * Se establece únicamente desde el claim firmado del JWT en
 * {@code JwtAuthenticationFilter} y <strong>siempre</strong> debe limpiarse en
 * un bloque {@code finally} para evitar fugas entre peticiones en el pool de
 * hilos.
 */
public final class TenantContext {

    private static final ThreadLocal<Integer> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Integer tenantId) {
        CURRENT_TENANT.set(Objects.requireNonNull(tenantId, "tenantId no puede ser null"));
    }

    public static Integer get() {
        return CURRENT_TENANT.get();
    }

    public static Integer require() {
        Integer tenantId = CURRENT_TENANT.get();
        if (tenantId == null) {
            throw new IllegalStateException("No hay un tenantId activo en el contexto de la petición.");
        }
        return tenantId;
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
