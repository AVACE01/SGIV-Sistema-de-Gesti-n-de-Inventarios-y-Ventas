package com.examen.Proyecto2No.security;

import com.examen.Proyecto2No.dto.MensajeResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limitador de tasa simple en memoria para los endpoints públicos de
 * autenticación y recuperación de contraseña (ADR-0008). Ventana fija por
 * IP + ruta; para múltiples instancias debe respaldarse con Redis/gateway.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> RUTAS_LIMITADAS = Set.of(
            "/auth/login",
            "/auth/register",
            "/auth/solicitar-codigo",
            "/auth/validar-codigo",
            "/auth/restablecer-password",
            "/auth/recuperar-password");

    private static final class Ventana {
        long inicio;
        int peticiones;
    }

    private final ConcurrentMap<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final boolean enabled;
    private final int maxRequests;
    private final long windowMs;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.max-requests:20}") int maxRequests,
            @Value("${app.rate-limit.window-ms:60000}") long windowMs,
            ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!enabled) {
            return true;
        }
        String path = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && path.startsWith(context)) {
            path = path.substring(context.length());
        }
        return !RUTAS_LIMITADAS.contains(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        String key = (ip != null ? ip : "desconocida") + "|" + request.getRequestURI();
        long ahora = System.currentTimeMillis();
        Ventana ventana = ventanas.compute(key, (clave, actual) -> {
            if (actual == null || ahora - actual.inicio >= windowMs) {
                Ventana nueva = new Ventana();
                nueva.inicio = ahora;
                nueva.peticiones = 1;
                return nueva;
            }
            actual.peticiones++;
            return actual;
        });

        if (ventana.peticiones > maxRequests) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(),
                    new MensajeResponse("Demasiadas solicitudes. Intenta nuevamente en un minuto."));
            return;
        }

        if (ventanas.size() > 10_000) {
            ventanas.entrySet().removeIf(entry -> ahora - entry.getValue().inicio >= windowMs);
        }
        filterChain.doFilter(request, response);
    }
}
