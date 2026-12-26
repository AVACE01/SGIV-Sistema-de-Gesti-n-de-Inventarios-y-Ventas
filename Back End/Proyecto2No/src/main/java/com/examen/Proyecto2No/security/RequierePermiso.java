package com.examen.Proyecto2No.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declara el permiso RBAC (clave de {@code Permiso.nombreClave}) necesario para
 * invocar un endpoint o todos los endpoints de un controlador.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequierePermiso {

    String value();
}
