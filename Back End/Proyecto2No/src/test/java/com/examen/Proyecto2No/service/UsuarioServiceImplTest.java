package com.examen.Proyecto2No.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.RecuperacionPassword;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.RecuperacionPasswordRepository;
import com.examen.Proyecto2No.repository.RolRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.security.LoginAttemptService;
import com.examen.Proyecto2No.security.TenantContext;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UsuarioServiceImplTest {

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private NegocioRepository negocioRepository;
    private RecuperacionPasswordRepository recuperacionRepository;
    private EmailService emailService;
    private WhatsAppService whatsAppService;
    private PasswordEncoder passwordEncoder;
    private LoginAttemptService loginAttemptService;
    private UsuarioServiceImpl service;

    @BeforeEach
    void setUp() {
        TenantContext.set(1);
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        negocioRepository = mock(NegocioRepository.class);
        Negocio negocio = new Negocio("Negocio Demo");
        negocio.setId(1);
        when(negocioRepository.getReferenceById(1)).thenReturn(negocio);
        recuperacionRepository = mock(RecuperacionPasswordRepository.class);
        emailService = mock(EmailService.class);
        whatsAppService = mock(WhatsAppService.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        loginAttemptService = mock(LoginAttemptService.class);
        service = new UsuarioServiceImpl(
                usuarioRepository,
                rolRepository,
                negocioRepository,
                recuperacionRepository,
                emailService,
                whatsAppService,
                passwordEncoder,
                loginAttemptService,
                new PasswordPolicy(8, true, true, true),
                true,
                5,
                15);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private Usuario usuarioConPassword(String password) {
        Negocio negocio = new Negocio("Negocio Demo");
        negocio.setId(1);
        Rol rol = new Rol(3, "Empleado");
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(5);
        usuario.setUsername("ana");
        usuario.setPassword(password);
        usuario.setEstado("Activo");
        usuario.setRol(rol);
        usuario.setTenant(negocio);
        return usuario;
    }

    @Test
    void registrarRechazaPasswordDebilSinGuardar() {
        UsuarioRequest request = new UsuarioRequest(
                "ana", "debil", "Ana", "ana@example.com", "555", 3, "Activo");

        assertThrows(IllegalArgumentException.class, () -> service.registrar(request));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registrarGuardaHashBcryptConPasswordFuerte() {
        when(usuarioRepository.existsByUsername("ana")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("ana@example.com")).thenReturn(false);
        when(rolRepository.findById(3)).thenReturn(Optional.of(new Rol(3, "Empleado")));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioRequest request = new UsuarioRequest(
                "ana", "ClaveSegura1", "Ana", "ana@example.com", "555", 3, "Activo");
        var response = service.registrar(request);

        assertEquals("ana", response.username());
        assertTrue(response.rol().nombre().equals("Empleado"));
        org.mockito.ArgumentCaptor<Usuario> captor = org.mockito.ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertTrue(captor.getValue().getPassword().startsWith("$2"));
        assertFalse(captor.getValue().getPassword().contains("ClaveSegura1"));
    }

    @Test
    void solicitarCodigoUsaMinutosConfiguradosDeExpiracion() {
        Usuario usuario = usuarioConPassword(passwordEncoder.encode("ClaveSegura1"));
        when(usuarioRepository.findByCorreoAndDeletedAtIsNull("ana@example.com"))
                .thenReturn(Optional.of(usuario));
        when(recuperacionRepository.findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(usuario))
                .thenReturn(Optional.empty());
        when(recuperacionRepository.save(any(RecuperacionPassword.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime antes = LocalDateTime.now().plusMinutes(14);
        service.solicitarCodigoRecuperacion("ana@example.com");
        LocalDateTime despues = LocalDateTime.now().plusMinutes(16);

        org.mockito.ArgumentCaptor<RecuperacionPassword> captor =
                org.mockito.ArgumentCaptor.forClass(RecuperacionPassword.class);
        verify(recuperacionRepository).save(captor.capture());
        RecuperacionPassword rec = captor.getValue();
        assertTrue(rec.getFechaExpiracion().isAfter(antes));
        assertTrue(rec.getFechaExpiracion().isBefore(despues));
        assertTrue(rec.getCodigoHash().startsWith("$2"));
        assertEquals(0, rec.getIntentos());
        verify(emailService).enviarCodigoRecuperacion(any(), any());
    }

    @Test
    void codigoExpiradoNoSeAcepta() {
        Usuario usuario = usuarioConPassword(passwordEncoder.encode("ClaveSegura1"));
        RecuperacionPassword rec = new RecuperacionPassword(
                usuario,
                passwordEncoder.encode("123456"),
                "ABCD1234",
                LocalDateTime.now().minusMinutes(1));
        when(usuarioRepository.findByCorreoAndDeletedAtIsNull("ana@example.com"))
                .thenReturn(Optional.of(usuario));
        when(recuperacionRepository.findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(usuario))
                .thenReturn(Optional.of(rec));

        assertFalse(service.validarCodigoRecuperacion("ana@example.com", "123456"));
    }

    @Test
    void maximoDeIntentosConfigurableInvalidaElCodigo() {
        Usuario usuario = usuarioConPassword(passwordEncoder.encode("ClaveSegura1"));
        RecuperacionPassword rec = new RecuperacionPassword(
                usuario,
                passwordEncoder.encode("123456"),
                "ABCD1234",
                LocalDateTime.now().plusMinutes(10));
        rec.setIntentos(4);
        when(usuarioRepository.findByCorreoAndDeletedAtIsNull("ana@example.com"))
                .thenReturn(Optional.of(usuario));
        when(recuperacionRepository.findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(usuario))
                .thenReturn(Optional.of(rec));

        assertFalse(service.validarCodigoRecuperacion("ana@example.com", "000000"));
        assertTrue(rec.getUsado());
        assertEquals(5, rec.getIntentos());
    }

    @Test
    void resetPasswordExplicitoAplicaLAPolitica() {
        Usuario usuario = usuarioConPassword(passwordEncoder.encode("ClaveSegura1"));
        when(usuarioRepository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(5, 1))
                .thenReturn(Optional.of(usuario));

        assertThrows(IllegalArgumentException.class, () -> service.resetPassword(5, "debil"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void resetPasswordSinValorGeneraPasswordTemporalQueCumplePolitica() {
        Usuario usuario = usuarioConPassword(passwordEncoder.encode("ClaveSegura1"));
        when(usuarioRepository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(5, 1))
                .thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        var respuesta = service.resetPassword(5, null);
        assertTrue(respuesta.isPresent());
        String mensaje = respuesta.get().mensaje();
        assertTrue(mensaje.contains("temporal"));
        String temporal = mensaje.substring(mensaje.lastIndexOf(' ') + 1).trim();
        assertTrue(new PasswordPolicy(8, true, true, true).esValida(temporal));
        assertTrue(passwordEncoder.matches(temporal, usuario.getPassword()));
    }
}
