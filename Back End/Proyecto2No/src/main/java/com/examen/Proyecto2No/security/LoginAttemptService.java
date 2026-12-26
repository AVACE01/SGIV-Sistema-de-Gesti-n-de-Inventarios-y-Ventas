package com.examen.Proyecto2No.security;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Service;

/**
 * Bloqueo temporal en memoria tras varios intentos fallidos de inicio de sesión.
 * Para despliegues con múltiples instancias debe sustituirse por un almacén
 * compartido (por ejemplo Redis); ver ADR-0008.
 */
@Service
public class LoginAttemptService {

    public static final int MAX_ATTEMPTS = 5;
    public static final long LOCK_SECONDS = 15 * 60;

    private static final class Estado {
        int fallos;
        Instant bloqueadoHasta = Instant.EPOCH;
    }

    private final ConcurrentMap<String, Estado> estados = new ConcurrentHashMap<>();

    public boolean estaBloqueado(String username) {
        if (username == null) {
            return false;
        }
        Estado estado = estados.get(username);
        if (estado == null) {
            return false;
        }
        if (estado.bloqueadoHasta.isAfter(Instant.now())) {
            return true;
        }
        if (!estado.bloqueadoHasta.equals(Instant.EPOCH)) {
            // Bloqueo expirado: reiniciamos el contador.
            estados.remove(username, estado);
        }
        return false;
    }

    public void registrarFallo(String username) {
        if (username == null) {
            return;
        }
        estados.compute(username, (clave, actual) -> {
            Estado estado = actual != null ? actual : new Estado();
            estado.fallos++;
            if (estado.fallos >= MAX_ATTEMPTS) {
                estado.bloqueadoHasta = Instant.now().plusSeconds(LOCK_SECONDS);
                estado.fallos = 0;
            }
            return estado;
        });
    }

    public void registrarExito(String username) {
        if (username != null) {
            estados.remove(username);
        }
    }
}
