package com.examen.Proyecto2No.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.security.JwtService;
import com.examen.Proyecto2No.security.JwtService.JwtClaims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pruebas de integración de autenticación multi-tenant (ADR-0014): claims del
 * JWT, rechazo de tokens antiguos/manipulados, usuarios bloqueados/eliminados y
 * negocio inactivo. Se omiten automáticamente sin Docker local y se ejecutan en
 * CI Ubuntu.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthMultiTenantIntegrationTest {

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
    private JwtService jwtService;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private NegocioRepository negocioRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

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

    private String registrarYLogin(String username, String correo, String telefono) {
        UsuarioRequest req = new UsuarioRequest(
                username, "ClaveSegura1", "Usuario " + username, correo, telefono, 1, "Activo");
        ResponseEntity<UsuarioResponse> reg = rest.postForEntity(
                url("/auth/register"), new HttpEntity<>(req, auth(null)), UsuarioResponse.class);
        assertEquals(HttpStatus.CREATED, reg.getStatusCode());

        ResponseEntity<LoginResponse> login = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", username, "password", "ClaveSegura1"), auth(null)),
                LoginResponse.class);
        assertEquals(HttpStatus.OK, login.getStatusCode());
        assertNotNull(login.getBody());
        return login.getBody().token();
    }

    private ResponseEntity<String> getVentas(String token) {
        return rest.exchange(url("/ventas"), HttpMethod.GET, new HttpEntity<>(auth(token)), String.class);
    }

    private String tokenAntiguoSinClaims(String username) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(username)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + 3_600_000L))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private String crearEmpleadoYLogin(String adminToken, String username, String correo, String telefono) {
        UsuarioRequest empleadoReq = new UsuarioRequest(
                username, "ClaveSegura1", "Empleado " + username, correo, telefono, 3, "Activo");
        ResponseEntity<UsuarioResponse> creado = rest.postForEntity(
                url("/usuarios"), new HttpEntity<>(empleadoReq, auth(adminToken)), UsuarioResponse.class);
        assertEquals(HttpStatus.CREATED, creado.getStatusCode());
        assertNotNull(creado.getBody());

        ResponseEntity<LoginResponse> login = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", username, "password", "ClaveSegura1"), auth(null)),
                LoginResponse.class);
        assertEquals(HttpStatus.OK, login.getStatusCode());
        assertNotNull(login.getBody());
        return login.getBody().token();
    }

    @Test
    void tokenSinTenantIdOTenantAlteradoEsRechazado() {
        String token = registrarYLogin("auth_tok", "auth_tok@example.com", "5553001");
        Usuario usuario = usuarioRepository.findByUsername("auth_tok").orElseThrow();

        JwtClaims claims = jwtService.extraerClaims(token);
        assertNotNull(claims);
        assertEquals(usuario.getIdUsuario(), claims.userId());
        assertEquals(usuario.getTenantId(), claims.tenantId());
        assertEquals("auth_tok", claims.username());

        assertEquals(HttpStatus.OK, getVentas(token).getStatusCode());

        // Token con el formato anterior (solo subject) debe quedar inválido.
        assertEquals(HttpStatus.UNAUTHORIZED, getVentas(tokenAntiguoSinClaims("auth_tok")).getStatusCode());

        // Token firmado pero con un tenant distinto al del usuario en BD.
        String otroTenant = jwtService.generarToken(
                usuario.getIdUsuario(), usuario.getTenantId() + 777, usuario.getUsername());
        assertEquals(HttpStatus.UNAUTHORIZED, getVentas(otroTenant).getStatusCode());

        // Token con firma manipulada.
        char ultimo = token.charAt(token.length() - 1);
        String manipulado = token.substring(0, token.length() - 1) + (ultimo == 'A' ? 'B' : 'A');
        assertEquals(HttpStatus.UNAUTHORIZED, getVentas(manipulado).getStatusCode());

        assertEquals(HttpStatus.UNAUTHORIZED, getVentas("token-invalido").getStatusCode());
    }

    @Test
    void usuarioBloqueadoYEliminadoNoPuedeUsarTokenNiLogin() {
        String adminToken = registrarYLogin("auth_estado", "auth_estado@example.com", "5553002");

        String tokenBloqueado = crearEmpleadoYLogin(
                adminToken, "auth_bloqueado", "auth_bloqueado@example.com", "5553003");
        Usuario bloqueado = usuarioRepository.findByUsername("auth_bloqueado").orElseThrow();
        ResponseEntity<String> cambioEstado = rest.exchange(
                url("/usuarios/" + bloqueado.getIdUsuario() + "/estado"),
                HttpMethod.PATCH,
                new HttpEntity<>(Map.of("estado", "Bloqueado"), auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.OK, cambioEstado.getStatusCode());

        assertEquals(HttpStatus.UNAUTHORIZED, getVentas(tokenBloqueado).getStatusCode());
        ResponseEntity<String> loginBloqueado = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", "auth_bloqueado", "password", "ClaveSegura1"), auth(null)),
                String.class);
        assertEquals(HttpStatus.FORBIDDEN, loginBloqueado.getStatusCode());

        String tokenEliminado = crearEmpleadoYLogin(
                adminToken, "auth_eliminado", "auth_eliminado@example.com", "5553004");
        Usuario eliminado = usuarioRepository.findByUsername("auth_eliminado").orElseThrow();
        ResponseEntity<String> delete = rest.exchange(
                url("/usuarios/" + eliminado.getIdUsuario()),
                HttpMethod.DELETE,
                new HttpEntity<>(auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.NO_CONTENT, delete.getStatusCode());

        assertEquals(HttpStatus.UNAUTHORIZED, getVentas(tokenEliminado).getStatusCode());
        ResponseEntity<String> loginEliminado = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", "auth_eliminado", "password", "ClaveSegura1"), auth(null)),
                String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, loginEliminado.getStatusCode());
    }

    @Test
    void negocioInactivoBloqueaTokenYLogin() {
        String token = registrarYLogin("auth_negocio", "auth_negocio@example.com", "5553005");
        Usuario usuario = usuarioRepository.findByUsername("auth_negocio").orElseThrow();
        Negocio negocio = usuario.getTenant();
        assertNotNull(negocio);
        negocio.setActivo(false);
        negocioRepository.save(negocio);

        assertEquals(HttpStatus.UNAUTHORIZED, getVentas(token).getStatusCode());

        ResponseEntity<String> login = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", "auth_negocio", "password", "ClaveSegura1"), auth(null)),
                String.class);
        assertEquals(HttpStatus.FORBIDDEN, login.getStatusCode());
        assertNotNull(login.getBody());
        assertTrue(login.getBody().contains("negocio"));
    }
}
