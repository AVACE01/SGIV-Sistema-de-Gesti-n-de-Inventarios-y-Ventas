package com.examen.Proyecto2No.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.RolRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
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

/**
 * Pruebas de integración con MySQL real: RBAC por rol/permiso y flujo de
 * ventas (descuento/devolución de stock). Se omiten si Docker no está.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RbacVentasIntegrationTest {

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
    private NegocioRepository negocioRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void configurarClienteHttp() {
        rest.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @BeforeEach
    void crearUsuarios() {
        Negocio negocio = negocioRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> negocioRepository.save(new Negocio("Negocio Test RBAC")));
        crearSiNoExiste("admin_it", 1, negocio);
        crearSiNoExiste("supervisor_it", 2, negocio);
        crearSiNoExiste("empleado_it", 3, negocio);
    }

    private void crearSiNoExiste(String username, int idRol, Negocio negocio) {
        if (usuarioRepository.findByUsername(username).isPresent()) {
            return;
        }
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode("ClaveSegura1"));
        usuario.setNombre(username);
        usuario.setCorreo(username + "@example.com");
        usuario.setEstado("Activo");
        usuario.setRol(rolRepository.findById(idRol).orElseThrow());
        usuario.setTenant(negocio);
        usuarioRepository.save(usuario);
    }

    private String url(String path) {
        return path;
    }

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    private String login(String username) {
        ResponseEntity<LoginResponse> response = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", username, "password", "ClaveSegura1"), headers(null)),
                LoginResponse.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody().token();
    }

    private <T> ResponseEntity<T> get(String path, String token, Class<T> type) {
        return rest.exchange(url(path), HttpMethod.GET, new HttpEntity<>(headers(token)), type);
    }

    private <T> ResponseEntity<T> post(String path, Object body, String token, Class<T> type) {
        return rest.exchange(url(path), HttpMethod.POST, new HttpEntity<>(body, headers(token)), type);
    }

    private <T> ResponseEntity<T> delete(String path, String token, Class<T> type) {
        return rest.exchange(url(path), HttpMethod.DELETE, new HttpEntity<>(headers(token)), type);
    }

    @Test
    void permisosRealesPorRol() {
        String admin = login("admin_it");
        String supervisor = login("supervisor_it");
        String empleado = login("empleado_it");

        assertEquals(HttpStatus.OK, get("/productos", supervisor, String.class).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, get("/usuarios", supervisor, String.class).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, get("/productos", empleado, String.class).getStatusCode());
        assertEquals(HttpStatus.OK, get("/ventas", empleado, String.class).getStatusCode());
        assertEquals(HttpStatus.OK, get("/usuarios", admin, String.class).getStatusCode());
        assertEquals(HttpStatus.OK, get("/usuarios/roles", admin, String.class).getStatusCode());
    }

    @Test
    void ventaDescuentaStockYSuEliminacionLoRestaura() {
        String admin = login("admin_it");
        String empleado = login("empleado_it");

        TipoResponse tipo = post("/tipos", Map.of("nombreTipo", "Tipo IT"), admin, TipoResponse.class).getBody();
        assertNotNull(tipo);

        Map<String, Object> productoBody = Map.of(
                "nombre", "Producto IT",
                "cantidad", 5,
                "precio", 10.0,
                "idTipo", Map.of("idTipo", tipo.idTipo(), "nombreTipo", tipo.nombreTipo()));
        ProductoResponse producto = post("/productos", productoBody, admin, ProductoResponse.class).getBody();
        assertNotNull(producto);

        String tokenEmpleado = empleado;
        ResponseEntity<VentaResponse> venta = rest.exchange(
                url("/ventas"),
                HttpMethod.POST,
                new HttpEntity<>(Map.of(
                        "usuarioId", usuarioRepository.findByUsername("empleado_it").orElseThrow().getIdUsuario(),
                        "detalles", List.of(Map.of("idProducto", producto.idProducto(), "cantidad", 2, "precio", 10.0))),
                        headers(tokenEmpleado)),
                VentaResponse.class);
        assertEquals(HttpStatus.CREATED, venta.getStatusCode());
        assertNotNull(venta.getBody());
        assertEquals(20.0, venta.getBody().total());
        Integer ventaId = venta.getBody().id();

        ProductoResponse trasVenta = get("/productos/" + producto.idProducto(), admin, ProductoResponse.class).getBody();
        assertNotNull(trasVenta);
        assertEquals(3, trasVenta.cantidad());

        ResponseEntity<String> sinStock = rest.exchange(
                url("/ventas"),
                HttpMethod.POST,
                new HttpEntity<>(Map.of(
                        "usuarioId", usuarioRepository.findByUsername("empleado_it").orElseThrow().getIdUsuario(),
                        "detalles", List.of(Map.of("idProducto", producto.idProducto(), "cantidad", 10))),
                        headers(tokenEmpleado)),
                String.class);
        assertEquals(HttpStatus.BAD_REQUEST, sinStock.getStatusCode());

        ResponseEntity<String> eliminada = delete("/ventas/" + ventaId, tokenEmpleado, String.class);
        assertEquals(HttpStatus.OK, eliminada.getStatusCode());

        ProductoResponse trasEliminar = get("/productos/" + producto.idProducto(), admin, ProductoResponse.class).getBody();
        assertNotNull(trasEliminar);
        assertEquals(5, trasEliminar.cantidad());
    }
}
