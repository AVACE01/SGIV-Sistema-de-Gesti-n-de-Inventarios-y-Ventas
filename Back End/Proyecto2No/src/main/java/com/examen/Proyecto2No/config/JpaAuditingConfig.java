package com.examen.Proyecto2No.config;

import com.examen.Proyecto2No.security.UsuarioAutenticado;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Configuración de JPA Auditing (ADR-0015).
 * <p>
 * El auditor es el {@code id} ({@code Integer}) del usuario autenticado
 * publicado en {@link SecurityContextHolder} como {@link UsuarioAutenticado}.
 * Durante el bootstrap ({@code DevDataInitializer}) o registro público sin
 * sesión devuelve {@link Optional#empty()}, almacenando {@code NULL} en
 * {@code created_by}.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    @Bean
    public AuditorAware<Integer> auditorProvider() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return Optional.empty();
            }
            Object principal = authentication.getPrincipal();
            if (principal instanceof UsuarioAutenticado usuario && usuario.id() != null) {
                return Optional.of(usuario.id());
            }
            return Optional.empty();
        };
    }
}
