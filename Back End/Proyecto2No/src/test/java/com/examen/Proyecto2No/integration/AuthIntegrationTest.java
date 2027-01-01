package com.examen.Proyecto2No.integration;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.repository.RecuperacionPasswordRepository;
import com.examen.Proyecto2No.repository.RolRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de integración reales con MySQL en Testcontainers: Flyway crea el
 * esquema/seed desde cero, login emite JWT y el registro público no permite
 * escalar privilegios. Se omiten automáticamente si Docker no está disponible.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0.36")
            .withDatabaseName("examenproducto")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("app.rate-limit.enabled", () -> "false");
    }

    @Autowired
    private TestRestTemplate rest;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private RolRepository rolRepository;
    @Autowired
    private RecuperacionPasswordRepository recuperacionRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void configurarClienteHttp() {
        rest.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    private String url(String path) {
        return path;
    }

    private HttpHeaders auth(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    private String login(String username, String password) {
        ResponseEntity<LoginResponse> response = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", username, "password", password), auth(null)),
                LoginResponse.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody().token();
    }

    @Test
    void flywayCreaEsquemaYSemillaRbacSobreBdLimpia() {
        assertEquals(3, rolRepository.count());
        assertTrue(rolRepository.findById(1).orElseThrow().getPermisos().size() == 10);
        assertTrue(rolRepository.findById(2).orElseThrow().getPermisos().size() == 9);
        assertTrue(rolRepository.findById(3).orElseThrow().getPermisos().size() == 1);
    }

    @Test
    void registroPublicoCreaNegocioYAdminYRechazaPasswordDebil() {
        UsuarioRequest registro = new UsuarioRequest(
                "adminNuevo1", "ClaveSegura1", "Admin Nuevo", "adminnuevo1@example.com", "5550001", 3, "Activo");
        ResponseEntity<UsuarioResponse> creado = rest.postForEntity(
                url("/auth/register"), new HttpEntity<>(registro, auth(null)), UsuarioResponse.class);
        assertEquals(HttpStatus.CREATED, creado.getStatusCode());
        assertNotNull(creado.getBody());
        assertEquals(1, creado.getBody().idRol());
        assertEquals("Administrador", creado.getBody().rol().nombre());

        UsuarioRequest debil = new UsuarioRequest(
                "debil1", "debil12", "Debil", "debil1@example.com", "5550002", 3, "Activo");
        ResponseEntity<MensajeResponse> rechazado = rest.postForEntity(
                url("/auth/register"), new HttpEntity<>(debil, auth(null)), MensajeResponse.class);
        assertEquals(HttpStatus.BAD_REQUEST, rechazado.getStatusCode());
        assertNotNull(rechazado.getBody());
        assertTrue(rechazado.getBody().mensaje().contains("al menos 8"));
    }

    @Test
    void loginEmiteJwtConTenantIdYProtegeEndpointsConRbacReal() {
        UsuarioRequest adminReq = new UsuarioRequest(
                "adminRbac1", "ClaveSegura1", "Admin RBAC", "adminrbac1@example.com", "5550003", 1, "Activo");
        rest.postForEntity(url("/auth/register"), new HttpEntity<>(adminReq, auth(null)), UsuarioResponse.class);
        String adminToken = login("adminRbac1", "ClaveSegura1");

        UsuarioRequest empReq = new UsuarioRequest(
                "empleado1", "ClaveSegura1", "Empleado Uno", "empleado1@example.com", "5550009", 3, "Activo");
        ResponseEntity<UsuarioResponse> empResp = rest.postForEntity(
                url("/usuarios"), new HttpEntity<>(empReq, auth(adminToken)), UsuarioResponse.class);
        assertEquals(HttpStatus.CREATED, empResp.getStatusCode());

        ResponseEntity<MensajeResponse> malas = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", "empleado1", "password", "Incorrecta1"), auth(null)),
                MensajeResponse.class);
        assertEquals(HttpStatus.UNAUTHORIZED, malas.getStatusCode());

        String token = login("empleado1", "ClaveSegura1");
        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3);

        ResponseEntity<String> sinToken = rest.exchange(
                url("/productos"), HttpMethod.GET, new HttpEntity<>(auth(null)), String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, sinToken.getStatusCode());

        ResponseEntity<String> productos = rest.exchange(
                url("/productos"), HttpMethod.GET, new HttpEntity<>(auth(token)), String.class);
        assertEquals(HttpStatus.FORBIDDEN, productos.getStatusCode());

        ResponseEntity<String> ventas = rest.exchange(
                url("/ventas"), HttpMethod.GET, new HttpEntity<>(auth(token)), String.class);
        assertEquals(HttpStatus.OK, ventas.getStatusCode());
    }

    @Test
    void codigoDeRecuperacionExpiraYNoSeAcepta() {
        UsuarioRequest registro = new UsuarioRequest(
                "recupera1", "ClaveSegura1", "Recupera Uno", "recupera1@example.com", "5550004", 3, "Activo");
        rest.postForEntity(url("/auth/register"), new HttpEntity<>(registro, auth(null)), UsuarioResponse.class);

        ResponseEntity<MensajeResponse> solicitud = rest.postForEntity(
                url("/auth/solicitar-codigo"),
                new HttpEntity<>(Map.of("contacto", "recupera1@example.com"), auth(null)),
                MensajeResponse.class);
        assertEquals(HttpStatus.OK, solicitud.getStatusCode());
        assertTrue(solicitud.getBody().mensaje().contains("Si el contacto"));

        var usuario = usuarioRepository.findByUsername("recupera1").orElseThrow();
        // Invalidar el código vigente y crear uno expirado con hash conocido.
        recuperacionRepository.findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(usuario)
                .ifPresent(rec -> {
                    rec.setUsado(true);
                    recuperacionRepository.save(rec);
                });
        var expirado = new com.examen.Proyecto2No.entity.RecuperacionPassword(
                usuario,
                passwordEncoder.encode("123456"),
                "EXPI1234",
                LocalDateTime.now().minusMinutes(1));
        recuperacionRepository.save(expirado);

        ResponseEntity<MensajeResponse> validar = rest.postForEntity(
                url("/auth/validar-codigo"),
                new HttpEntity<>(Map.of("contacto", "recupera1@example.com", "codigo", "123456"), auth(null)),
                MensajeResponse.class);
        assertEquals(HttpStatus.BAD_REQUEST, validar.getStatusCode());
    }
}
