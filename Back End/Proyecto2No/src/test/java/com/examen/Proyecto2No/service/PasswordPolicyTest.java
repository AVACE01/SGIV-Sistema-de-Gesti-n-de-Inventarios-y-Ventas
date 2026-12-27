package com.examen.Proyecto2No.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy(8, true, true, true);

    @Test
    void aceptaPasswordConLongitudMayusculaMinusculaYDigito() {
        assertTrue(policy.esValida("ClaveSegura1"));
        assertDoesNotThrow(() -> policy.validar("ClaveSegura1"));
    }

    @Test
    void rechazaPasswordVaciaONula() {
        assertFalse(policy.esValida(null));
        assertFalse(policy.esValida("   "));
        assertEquals("La contraseña es obligatoria",
                assertThrows(IllegalArgumentException.class, () -> policy.validar(" ")).getMessage());
    }

    @Test
    void rechazaPasswordCorta() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> policy.validar("Abc123"));
        assertTrue(ex.getMessage().contains("al menos 8"));
    }

    @Test
    void rechazaPasswordSinMayuscula() {
        assertFalse(policy.esValida("clavesegura1"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> policy.validar("clavesegura1"))
                .getMessage().contains("mayúscula"));
    }

    @Test
    void rechazaPasswordSinMinuscula() {
        assertFalse(policy.esValida("CLAVESEGURA1"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> policy.validar("CLAVESEGURA1"))
                .getMessage().contains("minúscula"));
    }

    @Test
    void rechazaPasswordSinDigito() {
        assertFalse(policy.esValida("ClaveSegura"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> policy.validar("ClaveSegura"))
                .getMessage().contains("número"));
    }

    @Test
    void rechazaPasswordMayorABcrypt72Bytes() {
        String larga = "Aa1" + "x".repeat(70);
        assertFalse(policy.esValida(larga));
    }

    @Test
    void respetaConfiguracionRelajada() {
        PasswordPolicy relajada = new PasswordPolicy(6, false, false, false);
        assertTrue(relajada.esValida("abcdef"));
        assertFalse(relajada.esValida("abc"));
    }
}
