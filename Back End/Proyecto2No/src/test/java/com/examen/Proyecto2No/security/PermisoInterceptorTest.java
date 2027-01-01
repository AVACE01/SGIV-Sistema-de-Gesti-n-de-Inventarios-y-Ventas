package com.examen.Proyecto2No.security;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.examen.Proyecto2No.controller.AuthController;
import com.examen.Proyecto2No.controller.ProductosController;
import com.examen.Proyecto2No.controller.TiposController;
import com.examen.Proyecto2No.controller.UsuarioController;
import com.examen.Proyecto2No.controller.VentaController;
import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.PermisoResponse;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.dto.RolResponse;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Permiso;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.exception.GlobalExceptionHandler;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.service.ProductosService;
import com.examen.Proyecto2No.service.TiposService;
import com.examen.Proyecto2No.service.UsuarioService;
import com.examen.Proyecto2No.service.VentaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PermisoInterceptorTest {

    private UsuarioRepository usuarioRepository;
    private UsuarioService usuarioService;
    private ProductosService productosService;
    private TiposService tiposService;
    private VentaService ventaService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        usuarioService = mock(UsuarioService.class);
        productosService = mock(ProductosService.class);
        tiposService = mock(TiposService.class);
        ventaService = mock(VentaService.class);

        AuthController authController = new AuthController();
        ReflectionTestUtils.setField(authController, "service", usuarioService);
        ReflectionTestUtils.setField(authController, "jwtService",
                new JwtService("clave-de-prueba-con-mas-de-32-bytes-0000", 3_600_000L));
        ReflectionTestUtils.setField(authController, "usuarioRepository", usuarioRepository);

        UsuarioController usuarioController = new UsuarioController();
        ReflectionTestUtils.setField(usuarioController, "usuarioService", usuarioService);

        ProductosController productosController = new ProductosController();
        ReflectionTestUtils.setField(productosController, "service", productosService);

        TiposController tiposController = new TiposController();
        ReflectionTestUtils.setField(tiposController, "service", tiposService);

        VentaController ventaController = new VentaController();
        ReflectionTestUtils.setField(ventaController, "ventaService", ventaService);

        PermisoInterceptor interceptor = new PermisoInterceptor(usuarioRepository, new ObjectMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(
                authController, usuarioController, productosController, tiposController, ventaController)
                .addInterceptors(interceptor)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private RequestPostProcessor autenticado(String username) {
        return request -> {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(username, null, List.of()));
            return request;
        };
    }

    private Usuario usuarioConPermisos(String username, String estado, String... claves) {
        Set<Permiso> permisos = new HashSet<>();
        for (int i = 0; i < claves.length; i++) {
            permisos.add(new Permiso(i + 1, claves[i], "Permiso " + claves[i]));
        }
        Rol rol = new Rol(10, "Rol de prueba");
        rol.setPermisos(permisos);

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setEstado(estado);
        usuario.setRol(rol);
        return usuario;
    }

    @Test
    void endpointProtegidoSinAutenticacionDevuelve401() throws Exception {
        mockMvc.perform(get("/productos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes iniciar sesión para realizar esta acción."));

        verifyNoInteractions(productosService);
    }

    @Test
    void usuarioDesconocidoDevuelve401() throws Exception {
        when(usuarioRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        mockMvc.perform(get("/productos").with(autenticado("fantasma")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("La sesión no es válida. Inicia sesión nuevamente."));

        verifyNoInteractions(productosService);
    }

    @Test
    void usuarioSinPermisoDevuelve403() throws Exception {
        when(usuarioRepository.findByUsername("ana"))
                .thenReturn(Optional.of(usuarioConPermisos("ana", "Activo", "ventas:ver")));

        mockMvc.perform(get("/productos").with(autenticado("ana")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(containsString("productos:ver")));

        mockMvc.perform(post("/productos")
                        .with(autenticado("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Laptop\",\"cantidad\":2,\"precio\":10.0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(containsString("productos:crear")));

        verifyNoInteractions(productosService);
    }

    @Test
    void permisoVerProductosPermiteListarPeroNoCrear() throws Exception {
        when(usuarioRepository.findByUsername("ana"))
                .thenReturn(Optional.of(usuarioConPermisos("ana", "Activo", "productos:ver")));
        when(productosService.listar()).thenReturn(List.of(
                new ProductoResponse(1, "Laptop", 2, 10.0, new TipoResponse(1, "Electrónica"))));

        mockMvc.perform(get("/productos").with(autenticado("ana")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Laptop"));

        mockMvc.perform(post("/productos")
                        .with(autenticado("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Laptop\",\"cantidad\":2,\"precio\":10.0}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void permisoCrearProductosPermiteCrear() throws Exception {
        when(usuarioRepository.findByUsername("ana"))
                .thenReturn(Optional.of(usuarioConPermisos("ana", "Activo", "productos:crear")));
        when(productosService.add(any())).thenReturn(
                new ProductoResponse(1, "Laptop", 2, 10.0, new TipoResponse(1, "Electrónica")));

        mockMvc.perform(post("/productos")
                        .with(autenticado("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Laptop\",\"cantidad\":2,\"precio\":10.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Laptop"));
    }

    @Test
    void permisosDeTiposSeValidanPorMetodo() throws Exception {
        when(usuarioRepository.findByUsername("ana"))
                .thenReturn(Optional.of(usuarioConPermisos("ana", "Activo", "tipos:ver")));
        when(tiposService.listar()).thenReturn(List.of(new TipoResponse(1, "Electrónica")));

        mockMvc.perform(get("/tipos").with(autenticado("ana")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreTipo").value("Electrónica"));

        mockMvc.perform(post("/tipos")
                        .with(autenticado("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreTipo\":\"Electrónica\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(containsString("tipos:crear")));
    }

    @Test
    void ventasRequiereVentasVer() throws Exception {
        when(usuarioRepository.findByUsername("ana"))
                .thenReturn(Optional.of(usuarioConPermisos("ana", "Activo", "ventas:ver")));
        when(ventaService.listarVentas()).thenReturn(List.of());

        mockMvc.perform(get("/ventas").with(autenticado("ana")))
                .andExpect(status().isOk());

        when(usuarioRepository.findByUsername("luis"))
                .thenReturn(Optional.of(usuarioConPermisos("luis", "Activo", "productos:ver")));

        mockMvc.perform(get("/ventas").with(autenticado("luis")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(containsString("ventas:ver")));
    }

    @Test
    void usuariosRequiereUsuariosGestionarEnTodosLosEndpoints() throws Exception {
        when(usuarioRepository.findByUsername("supervisor"))
                .thenReturn(Optional.of(usuarioConPermisos("supervisor", "Activo", "productos:ver")));
        when(usuarioRepository.findByUsername("admin"))
                .thenReturn(Optional.of(usuarioConPermisos("admin", "Activo", "usuarios:gestionar")));
        when(usuarioService.listarUsuarios()).thenReturn(List.of());
        when(usuarioService.listarRoles()).thenReturn(List.of());

        mockMvc.perform(get("/usuarios").with(autenticado("supervisor")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(containsString("usuarios:gestionar")));

        mockMvc.perform(get("/usuarios/roles").with(autenticado("supervisor")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/usuarios").with(autenticado("admin")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/usuarios/roles").with(autenticado("admin")))
                .andExpect(status().isOk());
    }

    @Test
    void cuentaBloqueadaDevuelve403AunqueTengaPermiso() throws Exception {
        when(usuarioRepository.findByUsername("ana"))
                .thenReturn(Optional.of(usuarioConPermisos("ana", "Bloqueado", "productos:ver")));

        mockMvc.perform(get("/productos").with(autenticado("ana")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(containsString("no está activa")));

        verifyNoInteractions(productosService);
    }

    @Test
    void endpointsDeAuthNoRequierenTokenNiPermisos() throws Exception {
        RolResponse rol = new RolResponse(
                1, 1, "Administrador",
                List.of(new PermisoResponse(1, "ventas:ver", "Ver ventas")));
        LoginResponse login = new LoginResponse(
                7, 7, "ana", "Ana Perez", "ana@example.com", "5551234567",
                1, "Administrador", rol, "Activo", "Inicio de sesión exitoso");
        Negocio negocio = new Negocio("Negocio Test");
        negocio.setId(1);
        Usuario usuarioLogin = new Usuario();
        usuarioLogin.setIdUsuario(7);
        usuarioLogin.setUsername("ana");
        usuarioLogin.setTenant(negocio);
        when(usuarioService.login("ana", "clave")).thenReturn(Optional.of(login));
        when(usuarioRepository.findByUsernameAndDeletedAtIsNull("ana")).thenReturn(Optional.of(usuarioLogin));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ana\",\"password\":\"clave\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Inicio de sesión exitoso"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        verify(usuarioRepository).findByUsernameAndDeletedAtIsNull("ana");
    }
}
