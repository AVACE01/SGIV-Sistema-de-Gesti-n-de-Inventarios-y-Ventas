package com.examen.Proyecto2No.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

/**
 * Envío de WhatsApp limitado a log en el alcance local/académico del proyecto.
 * No existe un proveedor de mensajería configurado; antes de producción debe
 * integrarse uno real. El código solo se registra en el perfil {@code dev}
 * y nunca en {@code prod} (ADR-0008).
 */
@Service
public class WhatsAppService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppService.class);

    private final boolean perfilDev;

    public WhatsAppService(Environment environment) {
        this.perfilDev = environment.acceptsProfiles(Profiles.of("dev"));
    }

    public void enviarCodigoRecuperacion(String telefono, String codigo) {
        if (perfilDev) {
            log.info("[WHATSAPP SERVICE][SOLO DEV] Código de recuperación para {}: {}", telefono, codigo);
        } else {
            log.info("[WHATSAPP SERVICE] Código de recuperación generado para {} (proveedor real no configurado).",
                    telefono);
        }
    }
}
