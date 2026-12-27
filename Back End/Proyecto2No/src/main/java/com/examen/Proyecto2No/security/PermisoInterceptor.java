package com.examen.Proyecto2No.security;

import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Autorización por permisos Rol–Permiso declarados con {@link RequierePermiso}.
 * La identidad y el tenant provienen del {@code SecurityContext} ya validado
 * por el filtro JWT ({@link JwtAuthenticationFilter}); nunca de una cabecera
 * enviada por el cliente (ADR-0008, ADR-0014, ADR-0015).
 */
@Component
public class PermisoInterceptor implements HandlerInterceptor {

    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public PermisoInterceptor(UsuarioRepository usuarioRepository, ObjectMapper objectMapper) {
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequierePermiso requiere = handlerMethod.getMethodAnnotation(RequierePermiso.class);
        if (requiere == null) {
            requiere = handlerMethod.getBeanType().getAnnotation(RequierePermiso.class);
        }
        if (requiere == null) {
            return true;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            return denegar(response, HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión para realizar esta acción.");
        }

        Optional<Usuario> usuarioOpt;
        Integer tenantEsperado = null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof UsuarioAutenticado autenticado) {
            tenantEsperado = autenticado.tenantId();
            usuarioOpt = usuarioRepository.findByIdUsuarioAndTenant_Id(
                    autenticado.id(), autenticado.tenantId());
        } else {
            usuarioOpt = usuarioRepository.findByUsername(authentication.getName());
        }

        if (usuarioOpt.isEmpty()) {
            return denegar(response, HttpStatus.UNAUTHORIZED,
                    "La sesión no es válida. Inicia sesión nuevamente.");
        }

        Usuario usuario = usuarioOpt.get();
        if (usuario.isEliminado() || !"Activo".equalsIgnoreCase(usuario.getEstado())) {
            return denegar(response, HttpStatus.FORBIDDEN,
                    "Tu cuenta no está activa. Contacta al administrador.");
        }

        Negocio negocio = usuario.getTenant();
        if (negocio != null && !negocio.isOperativo()) {
            return denegar(response, HttpStatus.FORBIDDEN,
                    "El negocio no está activo. Contacta al administrador.");
        }

        if (tenantEsperado != null && !tenantEsperado.equals(usuario.getTenantId())) {
            return denegar(response, HttpStatus.UNAUTHORIZED,
                    "La sesión no coincide con el negocio asignado.");
        }

        Rol rol = usuario.getRol();
        String permisoRequerido = requiere.value();
        boolean autorizado = rol != null
                && rol.getPermisos() != null
                && rol.getPermisos().stream().anyMatch(permiso -> permiso.getNombreClave() != null
                        && permiso.getNombreClave().equalsIgnoreCase(permisoRequerido));

        if (!autorizado) {
            return denegar(response, HttpStatus.FORBIDDEN,
                    "No tienes permiso para realizar esta acción (se requiere " + permisoRequerido + ").");
        }
        return true;
    }

    private boolean denegar(HttpServletResponse response, HttpStatus status, String mensaje) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), new MensajeResponse(mensaje));
        return false;
    }
}
