package com.examen.Proyecto2No.security;

import com.examen.Proyecto2No.entity.Permiso;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Valida el JWT del encabezado {@code Authorization: Bearer <token>} y publica
 * la identidad autenticada en el {@code SecurityContext}. Sustituye a la antigua
 * cabecera {@code X-Usuario} (ADR-0008).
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
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            String username = jwtService.extraerUsername(token);
            if (username != null) {
                Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
                if (usuarioOpt.isPresent() && "Activo".equalsIgnoreCase(usuarioOpt.get().getEstado())) {
                    Usuario usuario = usuarioOpt.get();
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().getNombre()));
                    if (usuario.getRol().getPermisos() != null) {
                        for (Permiso permiso : usuario.getRol().getPermisos()) {
                            if (permiso.getNombreClave() != null) {
                                authorities.add(new SimpleGrantedAuthority("PERM_" + permiso.getNombreClave()));
                            }
                        }
                    }
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(usuario.getUsername(), null, authorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
