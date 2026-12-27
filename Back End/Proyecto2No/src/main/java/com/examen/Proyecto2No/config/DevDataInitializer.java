package com.examen.Proyecto2No.config;

import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.RolRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Solo perfil {@code dev}: si la base de datos está limpia (sin usuarios),
 * crea u obtiene el negocio inicial y crea un administrador inicial asociado a
 * ese negocio para poder iniciar sesión y usar el sistema.
 * Las credenciales se pueden sobrescribir con BOOTSTRAP_ADMIN_USERNAME /
 * BOOTSTRAP_ADMIN_PASSWORD. En {@code prod} no se ejecuta nunca.
 */
@Component
@Profile("dev")
public class DevDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataInitializer.class);
    private static final String NOMBRE_NEGOCIO_INICIAL = "Negocio Principal";

    private final NegocioRepository negocioRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public DevDataInitializer(
            NegocioRepository negocioRepository,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin.username:admin}") String adminUsername,
            @Value("${app.bootstrap.admin.password:Admin123!}") String adminPassword) {
        this.negocioRepository = negocioRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        Negocio negocioInicial = negocioRepository.findByNombre(NOMBRE_NEGOCIO_INICIAL)
                .orElseGet(() -> negocioRepository.findFirstByOrderByIdAsc()
                        .orElseGet(() -> negocioRepository.save(new Negocio(NOMBRE_NEGOCIO_INICIAL))));

        Rol rolAdmin = rolRepository.findById(1)
                .orElseGet(() -> rolRepository.save(new Rol(1, "Administrador")));

        Usuario admin = new Usuario();
        admin.setUsername(adminUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setNombre("Administrador");
        admin.setRol(rolAdmin);
        admin.setTenant(negocioInicial);
        admin.setEstado("Activo");
        admin.setRequiereCambioPassword(true);

        usuarioRepository.save(admin);
        log.warn("[DEV] Base de datos vacía: usuario administrador inicial '{}' creado en negocio '{}' (id={}). "
                + "Cambia su contraseña (app.bootstrap.admin.password / BOOTSTRAP_ADMIN_PASSWORD).",
                adminUsername, negocioInicial.getNombre(), negocioInicial.getId());
    }
}
