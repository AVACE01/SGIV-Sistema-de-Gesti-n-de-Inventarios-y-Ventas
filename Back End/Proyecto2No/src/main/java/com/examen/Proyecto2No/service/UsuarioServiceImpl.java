package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.dto.RolResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.UsuarioUpdateRequest;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.RecuperacionPassword;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.exception.CuentaBloqueadaException;
import com.examen.Proyecto2No.exception.DemasiadosIntentosException;
import com.examen.Proyecto2No.exception.RecursoDuplicadoException;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.RecuperacionPasswordRepository;
import com.examen.Proyecto2No.repository.RolRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.security.LoginAttemptService;
import com.examen.Proyecto2No.security.TenantContext;
import com.examen.Proyecto2No.security.UsuarioAutenticado;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioServiceImpl.class);
    private static final int ROL_ADMIN_ID = 1;
    private static final String ALFABETO_PASSWORD = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final String ALFABETO_MARCADOR = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UsuarioRepository repository;
    private final RolRepository rolRepository;
    private final NegocioRepository negocioRepository;
    private final RecuperacionPasswordRepository recuperacionPasswordRepository;
    private final EmailService emailService;
    private final WhatsAppService whatsAppService;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final PasswordPolicy passwordPolicy;
    private final boolean allowLegacyPlaintextPasswords;
    private final int maxIntentosCodigo;
    private final int minutosExpiracionCodigo;

    public UsuarioServiceImpl(
            UsuarioRepository repository,
            RolRepository rolRepository,
            NegocioRepository negocioRepository,
            RecuperacionPasswordRepository recuperacionPasswordRepository,
            EmailService emailService,
            WhatsAppService whatsAppService,
            PasswordEncoder passwordEncoder,
            LoginAttemptService loginAttemptService,
            PasswordPolicy passwordPolicy,
            @Value("${app.security.allow-legacy-plaintext-passwords:false}") boolean allowLegacyPlaintextPasswords,
            @Value("${app.security.recovery-code.max-attempts:5}") int maxIntentosCodigo,
            @Value("${app.security.recovery-code.expiration-minutes:15}") int minutosExpiracionCodigo) {
        this.repository = repository;
        this.rolRepository = rolRepository;
        this.negocioRepository = negocioRepository;
        this.recuperacionPasswordRepository = recuperacionPasswordRepository;
        this.emailService = emailService;
        this.whatsAppService = whatsAppService;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.passwordPolicy = passwordPolicy;
        this.allowLegacyPlaintextPasswords = allowLegacyPlaintextPasswords;
        this.maxIntentosCodigo = Math.max(1, maxIntentosCodigo);
        this.minutosExpiracionCodigo = Math.max(1, minutosExpiracionCodigo);
    }

    @Override
    public void validarDuplicados(String username, String correo) {
        if (username != null && !username.trim().isEmpty()) {
            if (repository.existsByUsername(username.trim())) {
                throw new RecursoDuplicadoException("El nombre de usuario ya está en uso");
            }
        }
        if (correo != null && !correo.trim().isEmpty()) {
            if (repository.existsByCorreo(correo.trim())) {
                throw new RecursoDuplicadoException("El correo ya está registrado");
            }
        }
    }

    /**
     * Registro público (ADR-0014): crea un nuevo negocio activo y su usuario
     * Administrador (rol 1) en una sola transacción.
     */
    @Override
    @Transactional
    public UsuarioResponse registrarNegocioYAdmin(UsuarioRequest request) {
        if (request == null || request.username() == null || request.username().trim().isEmpty()) {
            throw new IllegalArgumentException("El username es obligatorio");
        }
        if (request.password() == null || request.password().trim().isEmpty()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        String password = request.password().trim();
        passwordPolicy.validar(password);

        String username = request.username().trim();
        String correo = normalizarOpcional(request.correo());
        String telefono = normalizarOpcional(request.telefono());
        String nombre = normalizarOpcional(request.nombre());
        if (nombre == null) {
            nombre = username;
        }

        validarDuplicados(username, correo);

        String nombreNegocio = generarNombreNegocioUnico(nombre, username);
        Negocio negocio = negocioRepository.save(new Negocio(nombreNegocio));

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setTelefono(telefono);
        usuario.setEstado("Activo");
        usuario.setRequiereCambioPassword(false);
        usuario.setRol(resolverRol(ROL_ADMIN_ID));
        usuario.setTenant(negocio);

        return DtoMapper.toUsuarioResponse(repository.save(usuario));
    }

    /**
     * Registro administrativo dentro del tenant autenticado (ADR-0014):
     * fuerza el {@code tenantId} desde {@link TenantContext} y prohíbe crear
     * otro usuario con rol Administrador ({@code id_rol = 1}).
     */
    @Override
    @Transactional
    public UsuarioResponse registrar(UsuarioRequest request) {
        if (request == null || request.username() == null || request.username().trim().isEmpty()) {
            throw new IllegalArgumentException("El username es obligatorio");
        }
        if (request.password() == null || request.password().trim().isEmpty()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        Integer idRolSolicitado = request.idRol() != null ? request.idRol() : 3;
        if (idRolSolicitado == ROL_ADMIN_ID) {
            throw new IllegalArgumentException(
                    "Un administrador de negocio no puede crear otro usuario Administrador.");
        }

        String password = request.password().trim();
        passwordPolicy.validar(password);

        String username = request.username().trim();
        String correo = normalizarOpcional(request.correo());
        String telefono = normalizarOpcional(request.telefono());
        String nombre = normalizarOpcional(request.nombre());
        if (nombre == null) {
            nombre = username;
        }

        validarDuplicados(username, correo);

        Integer tenantId = TenantContext.require();
        Negocio negocio = negocioRepository.getReferenceById(tenantId);

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setTelefono(telefono);
        usuario.setEstado(request.estado() != null && !request.estado().trim().isEmpty()
                ? request.estado().trim()
                : "Activo");
        usuario.setRequiereCambioPassword(false);
        usuario.setRol(resolverRol(idRolSolicitado));
        usuario.setTenant(negocio);

        Usuario guardado = repository.save(usuario);
        return DtoMapper.toUsuarioResponse(guardado);
    }

    @Override
    @Transactional
    public Optional<LoginResponse> login(String username, String password) {
        String user = username == null ? null : username.trim();
        if (user == null || password == null) {
            return Optional.empty();
        }
        if (loginAttemptService.estaBloqueado(user)) {
            throw new DemasiadosIntentosException(
                    "Demasiados intentos fallidos. Intenta nuevamente en unos minutos.");
        }

        Optional<Usuario> usuarioOpt = repository.findByUsername(user);
        if (usuarioOpt.isEmpty() || usuarioOpt.get().isEliminado()
                || !passwordCoincide(password, usuarioOpt.get().getPassword())) {
            loginAttemptService.registrarFallo(user);
            return Optional.empty();
        }

        Usuario usuario = usuarioOpt.get();
        if ("Bloqueado".equalsIgnoreCase(usuario.getEstado())) {
            throw new CuentaBloqueadaException("Tu cuenta se encuentra bloqueada. Contacta al administrador.");
        }

        Negocio negocio = usuario.getTenant();
        if (negocio == null || !negocio.isOperativo()) {
            throw new CuentaBloqueadaException("El negocio asociado no está activo. Contacta al administrador.");
        }

        // Upgrade transparente de contraseñas heredadas en texto plano (solo perfil dev).
        if (!esHashBcrypt(usuario.getPassword())) {
            usuario.setPassword(passwordEncoder.encode(password));
            repository.save(usuario);
        }

        loginAttemptService.registrarExito(user);
        return Optional.of(DtoMapper.toLoginResponse(usuario, "Inicio de sesión exitoso"));
    }

    @Override
    @Transactional
    public boolean cambiarPasswordPorContacto(String contacto, String nuevaPassword) {
        if (contacto == null || nuevaPassword == null || contacto.trim().isEmpty()) {
            return false;
        }
        String password = nuevaPassword.trim();
        passwordPolicy.validar(password);
        Optional<Usuario> usuarioOpt = buscarUsuarioParaRecuperacion(contacto.trim());
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            usuario.setPassword(passwordEncoder.encode(password));
            usuario.setRequiereCambioPassword(false);
            repository.save(usuario);
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public void solicitarCodigoRecuperacion(String contacto) {
        if (contacto == null || contacto.trim().isEmpty()) {
            throw new IllegalArgumentException("El contacto es obligatorio.");
        }
        String contactoLimpio = contacto.trim();

        // Respuesta genérica: no revelar si el contacto está registrado ni si hay
        // teléfonos duplicados entre negocios (ADR-0014).
        Optional<Usuario> usuarioOpt = buscarUsuarioParaRecuperacion(contactoLimpio);
        if (usuarioOpt.isEmpty()) {
            return;
        }
        Usuario usuario = usuarioOpt.get();

        // Invalidar códigos previos no usados del usuario.
        recuperacionPasswordRepository.findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(usuario)
                .ifPresent(anterior -> {
                    anterior.setUsado(true);
                    recuperacionPasswordRepository.save(anterior);
                });

        String codigo = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        String hash = passwordEncoder.encode(codigo);
        String marcador = generarCadenaAleatoria(ALFABETO_MARCADOR, 8);
        LocalDateTime fechaExpiracion = LocalDateTime.now().plusMinutes(minutosExpiracionCodigo);

        RecuperacionPassword rec = new RecuperacionPassword(usuario, hash, marcador, fechaExpiracion);
        recuperacionPasswordRepository.save(rec);

        if (contactoLimpio.contains("@")) {
            emailService.enviarCodigoRecuperacion(contactoLimpio, codigo);
        } else {
            whatsAppService.enviarCodigoRecuperacion(contactoLimpio, codigo);
        }
    }

    @Override
    @Transactional
    public boolean validarCodigoRecuperacion(String contacto, String codigo) {
        if (contacto == null || codigo == null) {
            return false;
        }
        Optional<Usuario> usuarioOpt = buscarUsuarioParaRecuperacion(contacto.trim());
        if (usuarioOpt.isEmpty()) {
            return false;
        }
        return buscarCodigoValido(usuarioOpt.get(), codigo).isPresent();
    }

    @Override
    @Transactional
    public boolean restablecerPasswordConCodigo(String contacto, String codigo, String nuevaPassword) {
        if (contacto == null || codigo == null || nuevaPassword == null) {
            return false;
        }
        String password = nuevaPassword.trim();
        passwordPolicy.validar(password);
        Optional<Usuario> usuarioOpt = buscarUsuarioParaRecuperacion(contacto.trim());
        if (usuarioOpt.isEmpty()) {
            return false;
        }
        Usuario usuario = usuarioOpt.get();
        Optional<RecuperacionPassword> recOpt = buscarCodigoValido(usuario, codigo);
        if (recOpt.isEmpty()) {
            return false;
        }

        RecuperacionPassword rec = recOpt.get();
        rec.setUsado(true);
        recuperacionPasswordRepository.save(rec);

        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRequiereCambioPassword(false);
        repository.save(usuario);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarUsuarios() {
        Integer tenantId = TenantContext.require();
        return repository.findAllByTenant_IdAndDeletedAtIsNull(tenantId).stream()
                .map(DtoMapper::toUsuarioResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RolResponse> listarRoles() {
        return rolRepository.findAll().stream()
                .map(DtoMapper::toRolResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UsuarioResponse> buscarPorId(int id) {
        Integer tenantId = TenantContext.require();
        return repository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .map(DtoMapper::toUsuarioResponse);
    }

    @Override
    @Transactional
    public Optional<UsuarioResponse> actualizarUsuario(int id, UsuarioUpdateRequest request) {
        Integer tenantId = TenantContext.require();
        Optional<Usuario> usuarioOpt = repository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(id, tenantId);
        if (usuarioOpt.isEmpty()) {
            return Optional.empty();
        }

        Usuario usuario = usuarioOpt.get();
        if (request != null) {
            if (request.nombre() != null) {
                usuario.setNombre(request.nombre());
            }
            if (request.correo() != null) {
                usuario.setCorreo(request.correo());
            }
            if (request.telefono() != null) {
                usuario.setTelefono(request.telefono());
            }
            if (request.estado() != null) {
                usuario.setEstado(request.estado());
            }
            if (request.idRol() != null) {
                if (request.idRol() == ROL_ADMIN_ID
                        && (usuario.getRol() == null || usuario.getRol().getIdRol() != ROL_ADMIN_ID)) {
                    throw new IllegalArgumentException(
                            "Un administrador de negocio no puede promover otro usuario a Administrador.");
                }
                rolRepository.findById(request.idRol()).ifPresent(usuario::setRol);
            }
        }

        return Optional.of(DtoMapper.toUsuarioResponse(repository.save(usuario)));
    }

    @Override
    @Transactional
    public Optional<MensajeResponse> cambiarEstado(int id, String estado) {
        Integer tenantId = TenantContext.require();
        Optional<Usuario> usuarioOpt = repository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(id, tenantId);
        if (usuarioOpt.isEmpty()) {
            return Optional.empty();
        }

        Usuario usuario = usuarioOpt.get();
        if (estado != null) {
            usuario.setEstado(estado);
            repository.save(usuario);
        }

        return Optional.of(new MensajeResponse("Estado actualizado a " + estado));
    }

    @Override
    @Transactional
    public Optional<MensajeResponse> resetPassword(int id, String nuevaPassword) {
        Integer tenantId = TenantContext.require();
        Optional<Usuario> usuarioOpt = repository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(id, tenantId);
        if (usuarioOpt.isEmpty()) {
            return Optional.empty();
        }

        Usuario usuario = usuarioOpt.get();
        boolean generada = nuevaPassword == null || nuevaPassword.isBlank();
        String nueva;
        if (generada) {
            nueva = generarPasswordTemporalValida(12);
        } else {
            nueva = nuevaPassword.trim();
            passwordPolicy.validar(nueva);
        }
        usuario.setPassword(passwordEncoder.encode(nueva));
        usuario.setRequiereCambioPassword(true);
        repository.save(usuario);

        String mensaje = generada
                ? "Contraseña restablecida exitosamente. Contraseña temporal: " + nueva
                : "Contraseña reseteada exitosamente";
        return Optional.of(new MensajeResponse(mensaje));
    }

    @Override
    @Transactional
    public boolean eliminarUsuario(int id) {
        Integer tenantId = TenantContext.require();
        Optional<Usuario> usuarioOpt = repository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(id, tenantId);
        if (usuarioOpt.isEmpty()) {
            return false;
        }
        Usuario usuario = usuarioOpt.get();
        usuario.setDeletedAt(LocalDateTime.now());
        usuario.setDeletedBy(obtenerUsuarioIdActual());
        usuario.setEstado("Bloqueado");
        repository.save(usuario);
        return true;
    }

    /**
     * Regla ADR-0014 para teléfono duplicado en recuperación:
     * 1. Busca primero por correo exacto (UNIQUE global en V1).
     * 2. Si no coincide por correo, busca por teléfono entre usuarios no eliminados.
     * 3. Si existen múltiples usuarios con el mismo teléfono, registra advertencia
     *    sin exponer datos sensibles y devuelve {@link Optional#empty()}.
     */
    private Optional<Usuario> buscarUsuarioParaRecuperacion(String contacto) {
        Optional<Usuario> porCorreo = repository.findByCorreoAndDeletedAtIsNull(contacto);
        if (porCorreo.isPresent()) {
            return porCorreo;
        }
        List<Usuario> porTelefono = repository.findAllByTelefonoAndDeletedAtIsNull(contacto);
        if (porTelefono.size() == 1) {
            return Optional.of(porTelefono.get(0));
        }
        if (porTelefono.size() > 1) {
            log.warn("Recuperación por teléfono omitida: múltiples usuarios comparten el número.");
        }
        return Optional.empty();
    }

    private Optional<RecuperacionPassword> buscarCodigoValido(Usuario usuario, String codigo) {
        Optional<RecuperacionPassword> recOpt = recuperacionPasswordRepository
                .findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(usuario);
        if (recOpt.isEmpty()) {
            return Optional.empty();
        }
        RecuperacionPassword rec = recOpt.get();
        if (rec.getFechaExpiracion() == null || !rec.getFechaExpiracion().isAfter(LocalDateTime.now())) {
            return Optional.empty();
        }
        String hash = rec.getCodigoHash();
        if (hash == null || codigo == null || !passwordEncoder.matches(codigo.trim(), hash)) {
            int intentos = rec.getIntentos() != null ? rec.getIntentos() : 0;
            rec.setIntentos(intentos + 1);
            if (intentos + 1 >= maxIntentosCodigo) {
                rec.setUsado(true);
            }
            recuperacionPasswordRepository.save(rec);
            return Optional.empty();
        }
        return Optional.of(rec);
    }

    private boolean passwordCoincide(String passwordPlano, String passwordAlmacenada) {
        if (passwordAlmacenada == null) {
            return false;
        }
        if (esHashBcrypt(passwordAlmacenada)) {
            return passwordEncoder.matches(passwordPlano, passwordAlmacenada);
        }
        // Compatibilidad transitoria con contraseñas heredadas en texto plano (solo dev).
        return allowLegacyPlaintextPasswords && passwordAlmacenada.equals(passwordPlano);
    }

    private boolean esHashBcrypt(String valor) {
        return valor != null && (valor.startsWith("$2a$") || valor.startsWith("$2b$") || valor.startsWith("$2y$"));
    }

    private String generarNombreNegocioUnico(String nombre, String username) {
        String base = "Negocio de " + (nombre != null && !nombre.isBlank() ? nombre : username);
        if (base.length() > 110) {
            base = base.substring(0, 110);
        }
        String candidato = base;
        int intento = 1;
        while (negocioRepository.findByNombre(candidato).isPresent()) {
            candidato = base + " " + (++intento);
        }
        return candidato;
    }

    private String generarPasswordTemporalValida(int longitud) {
        String candidata;
        do {
            candidata = generarCadenaAleatoria(ALFABETO_PASSWORD, longitud);
        } while (!passwordPolicy.esValida(candidata));
        return candidata;
    }

    private String generarCadenaAleatoria(String alfabeto, int longitud) {
        StringBuilder sb = new StringBuilder(longitud);
        for (int i = 0; i < longitud; i++) {
            sb.append(alfabeto.charAt(SECURE_RANDOM.nextInt(alfabeto.length())));
        }
        return sb.toString();
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return valor.trim();
    }

    private Rol resolverRol(Integer idRol) {
        int rolBuscado = idRol != null ? idRol : 3;
        return rolRepository.findById(rolBuscado)
                .orElseGet(() -> rolRepository.findAll().stream().findFirst()
                        .orElseGet(() -> rolRepository.save(new Rol(1, "Administrador"))));
    }

    private Integer obtenerUsuarioIdActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario.id();
        }
        return null;
    }
}
