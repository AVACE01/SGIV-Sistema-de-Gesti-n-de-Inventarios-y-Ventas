package com.examen.Proyecto2No.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.VentaDetalleRequest;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.entity.Venta;
import com.examen.Proyecto2No.repository.ProductosRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.repository.VentaRepository;
import java.util.HashMap;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pruebas de integración de auditoría JPA y soft delete (ADR-0015) con MySQL
 * real en Testcontainers. Se omiten automáticamente sin Docker local y se
 * ejecutan en CI Ubuntu.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuditoriaSoftDeleteIntegrationTest {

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
    private ProductosRepository productosRepository;
    @Autowired
    private VentaRepository ventaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;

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

    private Usuario usuario(String username) {
        return usuarioRepository.findByUsername(username).orElseThrow();
    }

    private Integer crearTipo(String token, String nombre) {
        ResponseEntity<TipoResponse> tipo = rest.postForEntity(
                url("/tipos"),
                new HttpEntity<>(Map.of("nombreTipo", nombre), auth(token)),
                TipoResponse.class);
        assertEquals(HttpStatus.OK, tipo.getStatusCode());
        assertNotNull(tipo.getBody());
        return tipo.getBody().idTipo();
    }

    private Integer crearProducto(String token, String nombre, int cantidad, Integer idTipo) {
        Map<String, Object> body = new HashMap<>();
        body.put("nombre", nombre);
        body.put("cantidad", cantidad);
        body.put("precio", 10.0);
        body.put("idTipo", Map.of("idTipo", idTipo, "nombreTipo", "Tipo"));
        body.put("tenantId", 999999);
        body.put("createdBy", 999999);
        body.put("updatedBy", 999999);
        body.put("deletedBy", 999999);

        ResponseEntity<ProductoResponse> producto = rest.postForEntity(
                url("/productos"), new HttpEntity<>(body, auth(token)), ProductoResponse.class);
        assertEquals(HttpStatus.OK, producto.getStatusCode());
        assertNotNull(producto.getBody());
        return producto.getBody().idProducto();
    }

    @Test
    void productoRegistraAuditoriaIgnoraCamposDelClienteYSoftDeleteConservaFila() {
        String adminToken = registrarYLogin("aud_producto", "aud_producto@example.com", "5552001");
        Usuario admin = usuario("aud_producto");
        assertNotNull(admin.getTenant());

        // Supervisor para comprobar que updated_by refleja al usuario autenticado real.
        UsuarioRequest supervisorReq = new UsuarioRequest(
                "aud_supervisor", "ClaveSegura1", "Supervisor Auditoria",
                "aud_supervisor@example.com", "5552002", 2, "Activo");
        ResponseEntity<UsuarioResponse> supervisorResp = rest.postForEntity(
                url("/usuarios"), new HttpEntity<>(supervisorReq, auth(adminToken)), UsuarioResponse.class);
        assertEquals(HttpStatus.CREATED, supervisorResp.getStatusCode());
        assertNotNull(supervisorResp.getBody());
        Usuario supervisor = usuario("aud_supervisor");
        assertEquals(admin.getTenantId(), supervisor.getTenantId());

        ResponseEntity<LoginResponse> supervisorLogin = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", "aud_supervisor", "password", "ClaveSegura1"), auth(null)),
                LoginResponse.class);
        assertEquals(HttpStatus.OK, supervisorLogin.getStatusCode());
        assertNotNull(supervisorLogin.getBody());
        String supervisorToken = supervisorLogin.getBody().token();

        Integer idTipo = crearTipo(adminToken, "Bebidas Auditoria");

        Map<String, Object> body = new HashMap<>();
        body.put("nombre", "Producto Auditoria");
        body.put("cantidad", 5);
        body.put("precio", 10.0);
        body.put("idTipo", Map.of("idTipo", idTipo, "nombreTipo", "Bebidas Auditoria"));
        // Intentos de falsificar tenant/auditoría desde el body: deben ignorarse.
        body.put("tenantId", 999999);
        body.put("createdBy", 999999);
        body.put("updatedBy", 999999);
        body.put("deletedBy", 999999);
        body.put("createdAt", "2000-01-01T00:00:00");
        body.put("deletedAt", "2000-01-01T00:00:00");

        ResponseEntity<ProductoResponse> creado = rest.postForEntity(
                url("/productos"), new HttpEntity<>(body, auth(adminToken)), ProductoResponse.class);
        assertEquals(HttpStatus.OK, creado.getStatusCode());
        assertNotNull(creado.getBody());
        Integer idProducto = creado.getBody().idProducto();

        Productos fila = productosRepository.findById(idProducto).orElseThrow();
        assertEquals(admin.getIdUsuario(), fila.getCreatedBy());
        assertEquals(admin.getTenantId(), fila.getTenantId());
        assertNotNull(fila.getCreatedAt());
        assertFalse(fila.getCreatedAt().getYear() == 2000);
        assertNotNull(fila.getUpdatedAt());
        assertFalse(fila.getUpdatedAt().getYear() == 2000);
        assertEquals(admin.getIdUsuario(), fila.getUpdatedBy());
        assertNull(fila.getDeletedAt());
        assertNull(fila.getDeletedBy());

        Map<String, Object> edicion = new HashMap<>();
        edicion.put("nombre", "Producto Auditoria Editado");
        edicion.put("cantidad", 8);
        edicion.put("precio", 12.0);
        edicion.put("idTipo", Map.of("idTipo", idTipo, "nombreTipo", "Bebidas Auditoria"));
        edicion.put("tenantId", 999999);
        edicion.put("createdBy", 999999);
        edicion.put("updatedBy", 999999);
        edicion.put("deletedBy", 999999);

        ResponseEntity<ProductoResponse> editado = rest.exchange(
                url("/productos/" + idProducto),
                HttpMethod.PUT,
                new HttpEntity<>(edicion, auth(supervisorToken)),
                ProductoResponse.class);
        assertEquals(HttpStatus.OK, editado.getStatusCode());
        assertNotNull(editado.getBody());
        assertEquals("Producto Auditoria Editado", editado.getBody().nombre());

        Productos trasEdicion = productosRepository.findById(idProducto).orElseThrow();
        assertEquals(admin.getIdUsuario(), trasEdicion.getCreatedBy());
        assertNotNull(trasEdicion.getCreatedAt());
        assertEquals(supervisor.getIdUsuario(), trasEdicion.getUpdatedBy());
        assertNotNull(trasEdicion.getUpdatedAt());
        assertEquals(admin.getTenantId(), trasEdicion.getTenantId());
        assertNull(trasEdicion.getDeletedAt());
        assertNull(trasEdicion.getDeletedBy());

        ResponseEntity<String> eliminado = rest.exchange(
                url("/productos/" + idProducto),
                HttpMethod.DELETE,
                new HttpEntity<>(auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.OK, eliminado.getStatusCode());

        Productos trasBorrado = productosRepository.findById(idProducto).orElseThrow();
        assertNotNull(trasBorrado.getDeletedAt());
        assertEquals(admin.getIdUsuario(), trasBorrado.getDeletedBy());
        assertEquals(admin.getIdUsuario(), trasBorrado.getCreatedBy());
        assertEquals(admin.getTenantId(), trasBorrado.getTenantId());

        assertEquals(HttpStatus.NOT_FOUND, rest.exchange(
                url("/productos/" + idProducto),
                HttpMethod.GET,
                new HttpEntity<>(auth(adminToken)),
                String.class).getStatusCode());
        ResponseEntity<String> listado = rest.exchange(
                url("/productos"),
                HttpMethod.GET,
                new HttpEntity<>(auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.OK, listado.getStatusCode());
        assertNotNull(listado.getBody());
        assertFalse(listado.getBody().contains("Producto Auditoria Editado"));
    }

    @Test
    void ventaYUsuarioSoftDeleteConservanAuditoriaYReglasDeNegocio() {
        String adminToken = registrarYLogin("aud_venta", "aud_venta@example.com", "5552011");
        Usuario admin = usuario("aud_venta");

        Integer idTipo = crearTipo(adminToken, "Tipo Ventas Auditoria");
        Integer idProducto = crearProducto(adminToken, "Producto Venta Auditoria", 10, idTipo);

        VentaRequest ventaReq = new VentaRequest(
                999999, List.of(new VentaDetalleRequest(idProducto, 3, 10.0)));
        ResponseEntity<VentaResponse> ventaResp = rest.postForEntity(
                url("/ventas"), new HttpEntity<>(ventaReq, auth(adminToken)), VentaResponse.class);
        assertEquals(HttpStatus.CREATED, ventaResp.getStatusCode());
        assertNotNull(ventaResp.getBody());
        Integer idVenta = ventaResp.getBody().id();
        assertEquals(admin.getUsername(), ventaResp.getBody().usuario().username());
        assertEquals("Producto Venta Auditoria",
                ventaResp.getBody().detalles().get(0).nombreProducto());

        Venta venta = ventaRepository.findById(idVenta).orElseThrow();
        assertEquals(admin.getIdUsuario(), venta.getCreatedBy());
        assertNotNull(venta.getCreatedAt());
        assertNull(venta.getDeletedAt());
        assertNull(venta.getDeletedBy());

        Productos trasVenta = productosRepository.findById(idProducto).orElseThrow();
        assertEquals(7, trasVenta.getCantidad());

        ResponseEntity<String> deleteVenta = rest.exchange(
                url("/ventas/" + idVenta),
                HttpMethod.DELETE,
                new HttpEntity<>(auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.OK, deleteVenta.getStatusCode());

        Venta ventaEliminada = ventaRepository.findById(idVenta).orElseThrow();
        assertNotNull(ventaEliminada.getDeletedAt());
        assertEquals(admin.getIdUsuario(), ventaEliminada.getDeletedBy());

        Productos trasEliminarVenta = productosRepository.findById(idProducto).orElseThrow();
        assertEquals(10, trasEliminarVenta.getCantidad());

        // Un segundo borrado no restaura stock de nuevo y responde 404.
        assertEquals(HttpStatus.NOT_FOUND, rest.exchange(
                url("/ventas/" + idVenta),
                HttpMethod.DELETE,
                new HttpEntity<>(auth(adminToken)),
                String.class).getStatusCode());
        assertEquals(10, productosRepository.findById(idProducto).orElseThrow().getCantidad());

        // Soft delete de usuario: la fila permanece, desaparece del listado y no puede iniciar sesión.
        UsuarioRequest empleadoReq = new UsuarioRequest(
                "aud_empleado", "ClaveSegura1", "Empleado Auditoria",
                "aud_empleado@example.com", "5552012", 3, "Activo");
        ResponseEntity<UsuarioResponse> empleadoResp = rest.postForEntity(
                url("/usuarios"), new HttpEntity<>(empleadoReq, auth(adminToken)), UsuarioResponse.class);
        assertEquals(HttpStatus.CREATED, empleadoResp.getStatusCode());
        assertNotNull(empleadoResp.getBody());
        Integer idEmpleado = empleadoResp.getBody().idUsuario();
        Usuario empleado = usuarioRepository.findById(idEmpleado).orElseThrow();
        assertEquals(admin.getTenantId(), empleado.getTenantId());

        ResponseEntity<String> deleteEmpleado = rest.exchange(
                url("/usuarios/" + idEmpleado),
                HttpMethod.DELETE,
                new HttpEntity<>(auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.NO_CONTENT, deleteEmpleado.getStatusCode());

        Usuario empleadoEliminado = usuarioRepository.findById(idEmpleado).orElseThrow();
        assertNotNull(empleadoEliminado.getDeletedAt());
        assertEquals(admin.getIdUsuario(), empleadoEliminado.getDeletedBy());

        ResponseEntity<String> loginEliminado = rest.postForEntity(
                url("/auth/login"),
                new HttpEntity<>(Map.of("username", "aud_empleado", "password", "ClaveSegura1"), auth(null)),
                String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, loginEliminado.getStatusCode());

        ResponseEntity<String> listadoUsuarios = rest.exchange(
                url("/usuarios"),
                HttpMethod.GET,
                new HttpEntity<>(auth(adminToken)),
                String.class);
        assertEquals(HttpStatus.OK, listadoUsuarios.getStatusCode());
        assertNotNull(listadoUsuarios.getBody());
        assertTrue(listadoUsuarios.getBody().contains("aud_venta"));
        assertFalse(listadoUsuarios.getBody().contains("aud_empleado"));
    }
}
