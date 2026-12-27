package com.examen.Proyecto2No.security;

import com.examen.Proyecto2No.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emisión y validación de JWT firmados con HMAC-SHA256 (ADR-0008, ADR-0014).
 * <p>
 * El token incluye los claims obligatorios {@code sub} ({@code username}),
 * {@code userId} ({@code Integer}) y {@code tenantId} ({@code Integer}).
 * Cualquier token anterior que no contenga {@code userId} o {@code tenantId}
 * es rechazado al parsear.
 */
@Service
public class JwtService {

    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_TENANT_ID = "tenantId";

    public record JwtClaims(Integer userId, Integer tenantId, String username) {
    }

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:7200000}") long expirationMs) {
        byte[] keyBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 32 bytes (JWT_SECRET)");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    public String generarToken(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario es obligatorio para emitir el JWT.");
        }
        return generarToken(usuario.getIdUsuario(), usuario.getTenantId(), usuario.getUsername());
    }

    public String generarToken(Integer userId, Integer tenantId, String username) {
        if (userId == null || tenantId == null || username == null || username.isBlank()) {
            throw new IllegalArgumentException("userId, tenantId y username son obligatorios para emitir el JWT.");
        }
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + expirationMs);
        return Jwts.builder()
                .subject(username)
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_TENANT_ID, tenantId)
                .issuedAt(ahora)
                .expiration(expiracion)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Valida firma, expiración y presencia obligatoria de {@code sub},
     * {@code userId} y {@code tenantId}. Si el token es antiguo, inválido,
     * expirado o manipulado, devuelve {@code null}.
     */
    public JwtClaims extraerClaims(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String username = claims.getSubject();
            Integer userId = extraerEntero(claims.get(CLAIM_USER_ID));
            Integer tenantId = extraerEntero(claims.get(CLAIM_TENANT_ID));
            if (username == null || username.isBlank() || userId == null || tenantId == null) {
                return null;
            }
            return new JwtClaims(userId, tenantId, username);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Devuelve el username del token únicamente si la firma es válida, no ha
     * expirado y contiene los claims obligatorios {@code userId} y
     * {@code tenantId}; en caso contrario devuelve {@code null}.
     */
    public String extraerUsername(String token) {
        JwtClaims claims = extraerClaims(token);
        return claims != null ? claims.username() : null;
    }

    private static Integer extraerEntero(Object valor) {
        if (valor instanceof Integer i) {
            return i;
        }
        if (valor instanceof Number n) {
            return n.intValue();
        }
        return null;
    }
}
