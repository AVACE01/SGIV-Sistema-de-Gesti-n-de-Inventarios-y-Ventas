package com.examen.Proyecto2No.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.dto.PermisoResponse;
import com.examen.Proyecto2No.dto.ProductoRequest;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.dto.RolResponse;
import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.VentaDetalleResponse;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.exception.CuentaBloqueadaException;
import com.examen.Proyecto2No.exception.GlobalExceptionHandler;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.security.JwtService;
import com.examen.Proyecto2No.service.ProductosService;
import com.examen.Proyecto2No.service.TiposService;
import com.examen.Proyecto2No.service.UsuarioService;
import com.examen.Proyecto2No.service.VentaService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ControllerSecurityTest {

    private static final RolResponse ROL_ADMIN = new RolResponse(
            1, 1, "Administrador",
            List.of(new PermisoResponse(1, "ventas:ver", "Ver ventas")));

    private static final UsuarioResponse USUARIO_RESPONSE = new UsuarioResponse(
            7, 7, "ana", "Ana Perez", "ana@example.com", "5551234567",
            1, "Administrador", ROL_ADMIN, "Activo", false);

    private UsuarioService usuarioService;
    private UsuarioRepository usuarioRepository;
    private ProductosService productosService;
    private TiposService tiposService;
    private VentaService ventaService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        usuarioService = mock(UsuarioService.class);
        usuarioRepository = mock(UsuarioRepository.class);
        productosService = mock(ProductosService.class);
        tiposService = mock(TiposService.class);
        ventaService = mock(VentaService.class);
        JwtService jwtService = new JwtService("clave-de-prueba-con-mas-de-32-bytes-0000", 3_600_000L);

        AuthController authController = new AuthController();
        ReflectionTestUtils.setField(authController, "service", usuarioService);
        ReflectionTestUtils.setField(authController, "jwtService", jwtService);
        ReflectionTestUtils.setField(authController, "usuarioRepository", usuarioRepository);

        UsuarioController usuarioController = new UsuarioController();
        ReflectionTestUtils.setField(usuarioController, "usuarioService", usuarioService);

        ProductosController productosController = new ProductosController();
        ReflectionTestUtils.setField(productosController, "service", productosService);

        TiposController tiposController = new TiposController();
        ReflectionTestUtils.setField(tiposController, "service", tiposService);

        VentaController ventaController = new VentaController();
        ReflectionTestUtils.setField(ventaController, "ventaService", ventaService);

        mockMvc = MockMvcBuilders.standaloneSetup(
                authController, usuarioController, productosController, tiposController, ventaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void loginExitosoDevuelveContratoSinPasswordYConToken() throws Exception {
        LoginResponse login = new LoginResponse(
                7, 7, "ana", "Ana Perez", "ana@example.com", "5551234567",
                1, "Administrador", ROL_ADMIN, "Activo", "Inicio de sesión exitoso");
        Negocio negocio = new Negocio("Negocio Test");
        negocio.setId(1);
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(7);
        usuario.setUsername("ana");
        usuario.setTenant(negocio);
        when(usuarioService.login("ana", "clave")).thenReturn(Optional.of(login));
        when(usuarioRepository.findByUsernameAndDeletedAtIsNull("ana")).thenReturn(Optional.of(usuario));

        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ana\",\"password\":\"clave\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Inicio de sesión exitoso"))
                .andExpect(jsonPath("$.id_usuario").value(7))
                .andExpect(jsonPath("$.id_rol").value(1))
                .andExpect(jsonPath("$.rol.nombre").value("Administrador"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("clave"))));
    }

    @Test
    void loginConCuentaBloqueadaDevuelve403() throws Exception {
        when(usuarioService.login("ana", "clave"))
                .thenThrow(new CuentaBloqueadaException("Tu cuenta se encuentra bloqueada. Contacta al administrador."));

        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ana\",\"password\":\"clave\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Tu cuenta se encuentra bloqueada. Contacta al administrador."));
    }

    @Test
    void loginSinCamposDevuelve400() throws Exception {
        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ana\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La contraseña es obligatoria"));
    }

    @Test
    void listarUsuariosNoExponePassword() throws Exception {
        when(usuarioService.listarUsuarios()).thenReturn(List.of(USUARIO_RESPONSE));

        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id_usuario").value(7))
                .andExpect(jsonPath("$[0].id_rol").value(1))
                .andExpect(jsonPath("$[0].rol.id_rol").value(1))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void crearUsuarioAceptaAliasSnakeCaseYDevuelve201SinPassword() throws Exception {
        when(usuarioService.registrar(any(UsuarioRequest.class))).thenReturn(USUARIO_RESPONSE);

        mockMvc.perform(post("/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ana\",\"password\":\"clave123\",\"nombre\":\"Ana Perez\","
                        + "\"correo\":\"ana@example.com\",\"id_rol\":1,\"estado\":\"Activo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id_usuario").value(7))
                .andExpect(jsonPath("$.password").doesNotExist());

        ArgumentCaptor<UsuarioRequest> captor = ArgumentCaptor.forClass(UsuarioRequest.class);
        verify(usuarioService).registrar(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(1, captor.getValue().idRol());
        org.junit.jupiter.api.Assertions.assertEquals("ana", captor.getValue().username());
    }

    @Test
    void usuarioControllerDelegaTodasLasOperacionesEnUsuarioService() throws Exception {
        when(usuarioService.listarRoles()).thenReturn(List.of(ROL_ADMIN));
        when(usuarioService.actualizarUsuario(eq(7), any())).thenReturn(Optional.of(USUARIO_RESPONSE));
        when(usuarioService.eliminarUsuario(7)).thenReturn(true);

        mockMvc.perform(get("/usuarios/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idRol").value(1))
                .andExpect(jsonPath("$[0].id_rol").value(1));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/usuarios/7")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Ana Actualizada\",\"idRol\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id_usuario").value(7));
        verify(usuarioService).actualizarUsuario(eq(7), any());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/usuarios/7"))
                .andExpect(status().isNoContent());
        verify(usuarioService).eliminarUsuario(7);

        java.util.Arrays.stream(UsuarioController.class.getDeclaredFields())
                .forEach(field -> org.junit.jupiter.api.Assertions.assertFalse(
                        field.getType().getPackageName().contains(".repository"),
                        "UsuarioController no debe depender de repositorios: " + field.getName()));
    }

    @Test
    void buscarUsuarioInexistenteDevuelve404() throws Exception {
        when(usuarioService.buscarPorId(99)).thenReturn(Optional.empty());
        mockMvc.perform(get("/usuarios/99")).andExpect(status().isNotFound());
    }

    @Test
    void cambiarEstadoYResetPasswordDevuelvenMensaje() throws Exception {
        when(usuarioService.cambiarEstado(7, "Bloqueado"))
                .thenReturn(Optional.of(new MensajeResponse("Estado actualizado a Bloqueado")));
        when(usuarioService.resetPassword(7, "nueva"))
                .thenReturn(Optional.of(new MensajeResponse("Contraseña reseteada exitosamente")));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/usuarios/7/estado")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"Bloqueado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Estado actualizado a Bloqueado"));

        mockMvc.perform(post("/usuarios/7/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nuevaPassword\":\"nueva\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Contraseña reseteada exitosamente"));
    }

    @Test
    void productosDevuelveDtoConTipoAnidadoYNoEntidad() throws Exception {
        ProductoResponse producto = new ProductoResponse(
                10, "Laptop", 4, 25.5, new TipoResponse(2, "Electronica"));
        when(productosService.listar()).thenReturn(List.of(producto));
        when(productosService.add(any(ProductoRequest.class))).thenReturn(producto);

        mockMvc.perform(get("/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idProducto").value(10))
                .andExpect(jsonPath("$[0].idTipo.idTipo").value(2))
                .andExpect(jsonPath("$[0].idTipo.nombreTipo").value("Electronica"))
                .andExpect(jsonPath("$[0].productosList").doesNotExist());

        mockMvc.perform(post("/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Laptop\",\"cantidad\":4,\"precio\":25.5,"
                        + "\"idTipo\":{\"idTipo\":2,\"nombreTipo\":\"Electronica\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idTipo.idTipo").value(2));

        ArgumentCaptor<ProductoRequest> captor = ArgumentCaptor.forClass(ProductoRequest.class);
        verify(productosService).add(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(2, captor.getValue().idTipo().idTipo());
    }

    @Test
    void productosRechazaDatosInvalidosCon400() throws Exception {
        mockMvc.perform(post("/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"\",\"cantidad\":-1,\"precio\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void tiposDevuelveDtoYCrud() throws Exception {
        TipoResponse tipo = new TipoResponse(2, "Electronica");
        when(tiposService.listar()).thenReturn(List.of(tipo));
        when(tiposService.add(any(TipoRequest.class))).thenReturn(tipo);
        when(tiposService.edit(eq(2), any(TipoRequest.class))).thenReturn(tipo);
        when(tiposService.delete(2)).thenReturn(tipo);

        mockMvc.perform(get("/tipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idTipo").value(2))
                .andExpect(jsonPath("$[0].nombreTipo").value("Electronica"));
        mockMvc.perform(post("/tipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreTipo\":\"Electronica\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idTipo").value(2));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/tipos/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreTipo\":\"Electronica\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/tipos/2"))
                .andExpect(status().isOk());
    }

    @Test
    void registrarVentaDevuelve201SinPasswordYConDetalles() throws Exception {
        ProductoResponse producto = new ProductoResponse(
                10, "Laptop", 2, 25.5, new TipoResponse(2, "Electronica"));
        VentaResponse venta = new VentaResponse(
                20, USUARIO_RESPONSE, LocalDateTime.of(2026, 1, 15, 10, 30), 51.0,
                List.of(new VentaDetalleResponse(1, producto, 25.5, 2)));
        when(ventaService.registrarVenta(any(VentaRequest.class))).thenReturn(venta);

        mockMvc.perform(post("/ventas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioId\":7,\"detalles\":[{\"idProducto\":10,\"cantidad\":2,\"precio\":25.5}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.usuario.id_usuario").value(7))
                .andExpect(jsonPath("$.usuario.password").doesNotExist())
                .andExpect(jsonPath("$.detalles[0].producto.idProducto").value(10))
                .andExpect(jsonPath("$.detalles[0].cantidad").value(2));

        ArgumentCaptor<VentaRequest> captor = ArgumentCaptor.forClass(VentaRequest.class);
        verify(ventaService).registrarVenta(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(7, captor.getValue().usuarioId());
        org.junit.jupiter.api.Assertions.assertEquals(10, captor.getValue().detalles().get(0).idProducto());
    }

    @Test
    void registrarVentaInvalidaDevuelve400() throws Exception {
        mockMvc.perform(post("/ventas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioId\":7,\"detalles\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La venta debe contener al menos un producto."));
    }

    @Test
    void eliminarVentaInexistenteDevuelve404() throws Exception {
        org.mockito.Mockito.doThrow(new IllegalArgumentException("Venta no encontrada con ID: 99"))
                .when(ventaService).eliminarVenta(99);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/ventas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Venta no encontrada con ID: 99"));
    }
}
