package com.examen.Proyecto2No.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TenantContextTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void guardaObtieneYLimpiaTenantId() {
        assertNull(TenantContext.get());
        TenantContext.set(7);
        assertEquals(7, TenantContext.get());
        assertEquals(7, TenantContext.require());
        TenantContext.clear();
        assertNull(TenantContext.get());
    }

    @Test
    void requireLanzaExcepcionSinTenantActivo() {
        assertThrows(IllegalStateException.class, TenantContext::require);
    }

    @Test
    void setRechazaNull() {
        assertThrows(NullPointerException.class, () -> TenantContext.set(null));
    }
}
