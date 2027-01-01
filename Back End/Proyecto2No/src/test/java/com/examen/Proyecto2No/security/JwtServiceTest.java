package com.examen.Proyecto2No.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "clave-secreta-de-prueba-muy-larga-para-hs256-123456";
    private JwtService jwtService;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 3600_000L);
        signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void generarYExtraerClaimsDesdeUsuario() {
        Negocio negocio = new Negocio("Tienda A");
        negocio.setId(10);
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(42);
        usuario.setUsername("adminA");
        usuario.setTenant(negocio);

        String token = jwtService.generarToken(usuario);
        JwtService.JwtClaims claims = jwtService.extraerClaims(token);

        assertNotNull(claims);
        assertEquals(42, claims.userId());
        assertEquals(10, claims.tenantId());
        assertEquals("adminA", claims.username());
        assertEquals("adminA", jwtService.extraerUsername(token));
    }

    @Test
    void rechazaTokenAntiguoSinTenantIdNiUserId() {
        Date ahora = new Date();
        String tokenViejo = Jwts.builder()
                .subject("adminA")
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + 3600_000L))
                .signWith(signingKey)
                .compact();

        assertNull(jwtService.extraerClaims(tokenViejo));
        assertNull(jwtService.extraerUsername(tokenViejo));
    }

    @Test
    void rechazaTokenSinTenantId() {
        Date ahora = new Date();
        String tokenIncompleto = Jwts.builder()
                .subject("adminA")
                .claim("userId", 42)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + 3600_000L))
                .signWith(signingKey)
                .compact();

        assertNull(jwtService.extraerClaims(tokenIncompleto));
    }

    @Test
    void rechazaTokenManipulado() {
        String token = jwtService.generarToken(42, 10, "adminA");
        String manipulado = token.substring(0, token.length() - 2) + "xx";

        assertNull(jwtService.extraerClaims(manipulado));
    }

    @Test
    void rechazaGenerarTokenSinTenantIdOUserId() {
        assertThrows(IllegalArgumentException.class, () -> jwtService.generarToken(null, 10, "adminA"));
        assertThrows(IllegalArgumentException.class, () -> jwtService.generarToken(42, null, "adminA"));
        assertThrows(IllegalArgumentException.class, () -> jwtService.generarToken(42, 10, " "));
    }
}
