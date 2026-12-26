package com.examen.Proyecto2No.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

/**
 * Envío de correo limitado a log en el alcance local/académico del proyecto.
 * No existe un proveedor SMTP configurado; antes de producción debe integrarse
 * un proveedor real. El código solo se registra en el perfil {@code dev}
 * (herramienta de prueba local) y nunca en {@code prod} (ADR-0008).
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final boolean perfilDev;

    public EmailService(Environment environment) {
        this.perfilDev = environment.acceptsProfiles(Profiles.of("dev"));
    }

    public void enviarCodigoRecuperacion(String correo, String codigo) {
        if (perfilDev) {
            log.info("[EMAIL SERVICE][SOLO DEV] Código de recuperación para {}: {}", correo, codigo);
        } else {
            log.info("[EMAIL SERVICE] Código de recuperación generado para {} (proveedor real no configurado).",
                    correo);
        }
    }
}
