package com.examen.Proyecto2No.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.ProductoRequest;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.VentaDetalleRequest;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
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
 * Pruebas de integración multi-tenant y soft delete (ADR-0014, ADR-0015) con
 * MySQL real en Testcontainers. Se omiten automáticamente sin Docker local y
 * se ejecutan en CI Ubuntu.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TenantIsolationIntegrationTest {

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

    private String registrarYLogin(String username, String correo, String tel) {
        UsuarioRequest req = new UsuarioRequest(
                username, "ClaveSegura1", "Admin " + username, correo, tel, 1, "Activo");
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

    @Test
    void aislamientoEntreDosNegociosYSoftDeleteConSnapshot() {
        String tokenA = registrarYLogin("negocioA", "a@example.com", "5551001");
        String tokenB = registrarYLogin("negocioB", "b@example.com", "5551002");

        // Negocio A crea tipo, producto y venta
        ResponseEntity<TipoResponse> tipoA = rest.postForEntity(
                url("/tipos"),
                new HttpEntity<>(new TipoRequest(null, "Bebidas A"), auth(tokenA)),
                TipoResponse.class);
        assertEquals(HttpStatus.OK, tipoA.getStatusCode());
        assertNotNull(tipoA.getBody());

        ResponseEntity<ProductoResponse> prodA = rest.postForEntity(
                url("/productos"),
                new HttpEntity<>(new ProductoRequest("Jugo A", 10, 15.0,
                        new TipoRequest(tipoA.getBody().idTipo(), tipoA.getBody().nombreTipo())), auth(tokenA)),
                ProductoResponse.class);
        assertEquals(HttpStatus.OK, prodA.getStatusCode());
        assertNotNull(prodA.getBody());

        // Negocio B no puede ver, editar ni borrar tipo/producto de A -> 404
        assertEquals(HttpStatus.NOT_FOUND, rest.exchange(
                url("/productos/" + prodA.getBody().idProducto()),
                HttpMethod.GET, new HttpEntity<>(auth(tokenB)), String.class).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, rest.exchange(
                url("/tipos/" + tipoA.getBody().idTipo()),
                HttpMethod.GET, new HttpEntity<>(auth(tokenB)), String.class).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, rest.exchange(
                url("/productos/" + prodA.getBody().idProducto()),
                HttpMethod.DELETE, new HttpEntity<>(auth(tokenB)), String.class).getStatusCode());

        // Negocio B no puede registrar una venta usando un producto de A
        VentaRequest ventaCruzada = new VentaRequest(
                999, List.of(new VentaDetalleRequest(prodA.getBody().idProducto(), 1, 15.0)));
        assertEquals(HttpStatus.BAD_REQUEST, rest.postForEntity(
                url("/ventas"), new HttpEntity<>(ventaCruzada, auth(tokenB)), String.class).getStatusCode());

        // Negocio A no puede crear otro Administrador dentro de su tenant
        UsuarioRequest otroAdmin = new UsuarioRequest(
                "adminA2", "ClaveSegura1", "Admin Dos", "a2@example.com", "5551003", 1, "Activo");
        assertEquals(HttpStatus.BAD_REQUEST, rest.postForEntity(
                url("/usuarios"), new HttpEntity<>(otroAdmin, auth(tokenA)), String.class).getStatusCode());

        // Tipo con producto activo rechaza borrado
        assertEquals(HttpStatus.BAD_REQUEST, rest.exchange(
                url("/tipos/" + tipoA.getBody().idTipo()),
                HttpMethod.DELETE, new HttpEntity<>(auth(tokenA)), String.class).getStatusCode());

        // Venta en A guarda snapshot nombreProducto y al borrar producto se conserva
        VentaRequest ventaA = new VentaRequest(
                999, List.of(new VentaDetalleRequest(prodA.getBody().idProducto(), 2, 15.0)));
        ResponseEntity<VentaResponse> ventaResp = rest.postForEntity(
                url("/ventas"), new HttpEntity<>(ventaA, auth(tokenA)), VentaResponse.class);
        assertEquals(HttpStatus.CREATED, ventaResp.getStatusCode());
        assertNotNull(ventaResp.getBody());
        assertEquals("Jugo A", ventaResp.getBody().detalles().get(0).nombreProducto());

        // Soft delete del producto A
        assertEquals(HttpStatus.OK, rest.exchange(
                url("/productos/" + prodA.getBody().idProducto()),
                HttpMethod.DELETE, new HttpEntity<>(auth(tokenA)), String.class).getStatusCode());

        // La venta histórica en A sigue mostrando el snapshot "Jugo A"
        ResponseEntity<VentaResponse> ventaHist = rest.exchange(
                url("/ventas/" + ventaResp.getBody().id()),
                HttpMethod.GET, new HttpEntity<>(auth(tokenA)), VentaResponse.class);
        assertEquals(HttpStatus.OK, ventaHist.getStatusCode());
        assertNotNull(ventaHist.getBody());
        assertFalse(ventaHist.getBody().detalles().isEmpty());
        assertTrue("Jugo A".equals(ventaHist.getBody().detalles().get(0).nombreProducto()));
    }
}
