package com.examen.Proyecto2No.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Política única de contraseñas para registro, cambio, reset y recuperación.
 * Por defecto exige al menos 8 caracteres con mayúscula, minúscula y dígito,
 * y limita a 72 bytes por la longitud máxima de BCrypt.
 */
@Component
public class PasswordPolicy {

    private static final int MAX_BCRYPT_BYTES = 72;

    private final int minLength;
    private final boolean requireUpper;
    private final boolean requireLower;
    private final boolean requireDigit;

    public PasswordPolicy(
            @Value("${app.security.password.min-length:8}") int minLength,
            @Value("${app.security.password.require-upper:true}") boolean requireUpper,
            @Value("${app.security.password.require-lower:true}") boolean requireLower,
            @Value("${app.security.password.require-digit:true}") boolean requireDigit) {
        this.minLength = Math.max(1, minLength);
        this.requireUpper = requireUpper;
        this.requireLower = requireLower;
        this.requireDigit = requireDigit;
    }

    public void validar(String password) {
        String motivo = motivoIncumplimiento(password);
        if (motivo != null) {
            throw new IllegalArgumentException(motivo);
        }
    }

    public boolean esValida(String password) {
        return motivoIncumplimiento(password) == null;
    }

    private String motivoIncumplimiento(String password) {
        if (password == null || password.isBlank()) {
            return "La contraseña es obligatoria";
        }
        String valor = password.trim();
        if (valor.length() < minLength) {
            return "La contraseña debe tener al menos " + minLength + " caracteres";
        }
        if (valor.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
            return "La contraseña no puede superar los " + MAX_BCRYPT_BYTES + " bytes";
        }
        if (requireUpper && valor.chars().noneMatch(Character::isUpperCase)) {
            return "La contraseña debe incluir al menos una letra mayúscula";
        }
        if (requireLower && valor.chars().noneMatch(Character::isLowerCase)) {
            return "La contraseña debe incluir al menos una letra minúscula";
        }
        if (requireDigit && valor.chars().noneMatch(Character::isDigit)) {
            return "La contraseña debe incluir al menos un número";
        }
        return null;
    }
}
