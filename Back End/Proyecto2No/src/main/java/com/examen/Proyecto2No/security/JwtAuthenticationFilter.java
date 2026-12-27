package com.examen.Proyecto2No.security;

import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Permiso;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.security.JwtService.JwtClaims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Valida el JWT del encabezado {@code Authorization: Bearer <token>} y publica
 * {@link UsuarioAutenticado} en el {@code SecurityContext} junto con
 * {@link TenantContext} (ADR-0008, ADR-0014, ADR-0015).
 * <p>
 * Nota de compatibilidad: los tokens emitidos antes de ADR-0014 que no
 * incluyan los claims {@code tenantId} y {@code userId} quedan automáticamente
 * inválidos y el usuario deberá iniciar sesión nuevamente.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith(BEARER_PREFIX)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                String token = header.substring(BEARER_PREFIX.length()).trim();
                JwtClaims claims = jwtService.extraerClaims(token);
                if (claims != null) {
                    Optional<Usuario> usuarioOpt = usuarioRepository.findByIdUsuarioAndTenant_Id(
                            claims.userId(), claims.tenantId());
                    if (usuarioOpt.isPresent()) {
                        Usuario usuario = usuarioOpt.get();
                        Negocio negocio = usuario.getTenant();
                        boolean usuarioActivo = "Activo".equalsIgnoreCase(usuario.getEstado())
                                && !usuario.isEliminado();
                        boolean negocioOperativo = negocio != null && negocio.isOperativo();
                        boolean tenantCoincide = claims.tenantId().equals(usuario.getTenantId());
                        boolean usernameCoincide = claims.username().equals(usuario.getUsername());

                        if (usuarioActivo && negocioOperativo && tenantCoincide && usernameCoincide) {
                            Rol rol = usuario.getRol();
                            String rolNombre = rol != null ? rol.getNombre() : null;
                            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                            Set<String> permisos = new HashSet<>();
                            if (rolNombre != null) {
                                authorities.add(new SimpleGrantedAuthority("ROLE_" + rolNombre));
                            }
                            if (rol != null && rol.getPermisos() != null) {
                                for (Permiso permiso : rol.getPermisos()) {
                                    if (permiso.getNombreClave() != null) {
                                        permisos.add(permiso.getNombreClave());
                                        authorities.add(new SimpleGrantedAuthority("PERM_" + permiso.getNombreClave()));
                                    }
                                }
                            }
                            UsuarioAutenticado principal = new UsuarioAutenticado(
                                    usuario.getIdUsuario(),
                                    usuario.getUsername(),
                                    usuario.getTenantId(),
                                    rolNombre,
                                    permisos);
                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(principal, null, authorities);
                            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                            TenantContext.set(usuario.getTenantId());
                        }
                    }
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
