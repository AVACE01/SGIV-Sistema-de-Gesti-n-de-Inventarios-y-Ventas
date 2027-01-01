package com.examen.Proyecto2No.controller;

import com.examen.Proyecto2No.dto.LoginRequest;
import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.dto.RecuperarPasswordRequest;
import com.examen.Proyecto2No.dto.RestablecerPasswordRequest;
import com.examen.Proyecto2No.dto.SolicitarCodigoRequest;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.ValidarCodigoRequest;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.security.JwtService;
import com.examen.Proyecto2No.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UsuarioService service;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        Optional<LoginResponse> resultado = service.login(request.username(), request.password());
        if (resultado.isPresent()) {
            LoginResponse loginData = resultado.get();
            Optional<Usuario> usuarioOpt = usuarioRepository.findByUsernameAndDeletedAtIsNull(loginData.username());
            if (usuarioOpt.isEmpty()
                    || usuarioOpt.get().getTenant() == null
                    || !usuarioOpt.get().getTenant().isOperativo()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new MensajeResponse("Tu cuenta o negocio no está activo."));
            }
            LoginResponse respuesta = loginData.conToken(jwtService.generarToken(usuarioOpt.get()));
            return ResponseEntity.ok(respuesta);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new MensajeResponse("Credenciales incorrectas"));
    }

    @PostMapping("/register")
    public ResponseEntity<?> registrar(@Valid @RequestBody UsuarioRequest request) {
        // ADR-0014: el registro público crea un nuevo negocio y su usuario
        // Administrador (rol 1) activo en la misma transacción, ignorando
        // cualquier idRol/estado enviado por el cliente.
        UsuarioRequest solicitudSegura = new UsuarioRequest(
                request.username(),
                request.password(),
                request.nombre(),
                request.correo(),
                request.telefono(),
                1,
                "Activo");
        UsuarioResponse creado = service.registrarNegocioYAdmin(solicitudSegura);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Paso 1A: Solicitar código de recuperación. Respuesta genérica para no
     * revelar si el contacto está registrado.
     */
    @PostMapping("/solicitar-codigo")
    public ResponseEntity<?> solicitarCodigo(@Valid @RequestBody SolicitarCodigoRequest datos) {
        service.solicitarCodigoRecuperacion(datos.contacto().trim());
        return ResponseEntity.ok(
                new MensajeResponse("Si el contacto está registrado, recibirás un código de verificación."));
    }

    /**
     * Paso 1B: Validar código de recuperación.
     */
    @PostMapping("/validar-codigo")
    public ResponseEntity<?> validarCodigo(@Valid @RequestBody ValidarCodigoRequest datos) {
        boolean valido = service.validarCodigoRecuperacion(datos.contacto().trim(), datos.codigo().trim());
        if (valido) {
            return ResponseEntity.ok(new MensajeResponse("Código validado correctamente."));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new MensajeResponse("El código ingresado es inválido o ha expirado."));
    }

    /**
     * Paso 2: Restablecer contraseña con código de validación.
     */
    @PostMapping("/restablecer-password")
    public ResponseEntity<?> restablecerPassword(@Valid @RequestBody RestablecerPasswordRequest datos) {
        boolean actualizado = service.restablecerPasswordConCodigo(
                datos.contacto().trim(), datos.codigo().trim(), datos.nuevaPassword().trim());
        if (actualizado) {
            return ResponseEntity.ok(
                    new MensajeResponse("Contraseña restablecida correctamente. Ya puedes iniciar sesión."));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new MensajeResponse("No se pudo restablecer la contraseña. El código es inválido o ha expirado."));
    }

    /**
     * Compatibilidad directa con endpoint anterior: /recuperar-password
     */
    @PostMapping("/recuperar-password")
    public ResponseEntity<?> cambiarPassword(@Valid @RequestBody RecuperarPasswordRequest datos) {
        boolean actualizado = service.cambiarPasswordPorContacto(
                datos.contacto().trim(), datos.nuevaPassword().trim());
        if (actualizado) {
            return ResponseEntity.ok(
                    new MensajeResponse("Contraseña restablecida correctamente. Ya puedes iniciar sesión."));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new MensajeResponse("No se pudo restablecer la contraseña."));
    }
}
