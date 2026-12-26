package com.examen.Proyecto2No.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Permiso;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.entity.Venta;
import com.examen.Proyecto2No.entity.VentaDetalle;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DtoMapperTest {

    private ObjectMapper objectMapper;
    private Usuario usuario;
    private Productos producto;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Permiso permiso = new Permiso(1, "ventas:ver", "Ver ventas");
        Set<Permiso> permisos = new HashSet<>();
        permisos.add(permiso);

        Rol rol = new Rol(1, "Administrador");
        rol.setPermisos(permisos);

        usuario = new Usuario("ana", "password-secreta", "Ana Perez", "ana@example.com", "5551234567", rol);
        usuario.setIdUsuario(7);
        usuario.setEstado("Activo");
        usuario.setRequiereCambioPassword(true);

        Tipos tipo = new Tipos(2, "Electronica");
        producto = new Productos(10, "Laptop");
        producto.setCantidad(4);
        producto.setPrecio(25.5);
        producto.setIdTipo(tipo);
    }

    @Test
    void usuarioResponseNoExponePasswordYConservaAliasDelContrato() throws Exception {
        UsuarioResponse response = DtoMapper.toUsuarioResponse(usuario);

        String json = objectMapper.writeValueAsString(response);

        assertFalse(json.contains("password"), "La respuesta de usuario no debe contener el campo password");
        assertFalse(json.contains("password-secreta"), "La respuesta de usuario no debe contener el valor del password");
        assertTrue(json.contains("\"idUsuario\":7"));
        assertTrue(json.contains("\"id_usuario\":7"));
        assertTrue(json.contains("\"id_rol\":1"));
        assertTrue(json.contains("\"rol_nombre\":\"Administrador\""));
        assertTrue(json.contains("\"idRol\":1"));
        assertTrue(json.contains("\"id_rol\":1"));
        assertTrue(json.contains("\"nombreClave\":\"ventas:ver\""));
        assertTrue(json.contains("\"requiereCambioPassword\":true"));
    }

    @Test
    void loginResponseNoExponePasswordYConservaMensaje() throws Exception {
        LoginResponse response = DtoMapper.toLoginResponse(usuario, "Inicio de sesión exitoso");

        String json = objectMapper.writeValueAsString(response);

        assertFalse(json.contains("password"), "El login no debe devolver el campo password");
        assertFalse(json.contains("password-secreta"), "El login no debe devolver el valor del password");
        assertTrue(json.contains("\"mensaje\":\"Inicio de sesión exitoso\""));
        assertTrue(json.contains("\"id_usuario\":7"));
        assertTrue(json.contains("\"rol_nombre\":\"Administrador\""));
        assertTrue(json.contains("\"rol\":{"));
    }

    @Test
    void ventaResponseAnidaUsuarioSaneadoYDetallesConProducto() throws Exception {
        Venta venta = new Venta(20);
        venta.setUsuario(usuario);
        venta.setFechaRegistro(LocalDateTime.of(2026, 1, 15, 10, 30));
        venta.setTotal(51.0);

        VentaDetalle detalle = new VentaDetalle();
        detalle.setProducto(producto);
        detalle.setPrecio(25.5);
        detalle.setCantidad(2);
        venta.addDetalle(detalle);

        VentaResponse response = DtoMapper.toVentaResponse(venta);
        String json = objectMapper.writeValueAsString(response);

        assertFalse(json.contains("password"), "La venta no debe incluir el password del usuario");
        assertFalse(json.contains("password-secreta"), "La venta no debe incluir el valor del password");
        assertTrue(json.contains("\"usuario\":{"));
        assertTrue(json.contains("\"id_usuario\":7"));
        assertTrue(json.contains("\"detalles\":[{"));
        assertTrue(json.contains("\"idTipo\":{"));
        assertTrue(json.contains("\"idTipo\":2"));
        assertTrue(json.contains("\"nombreTipo\":\"Electronica\""));
    }

    @Test
    void ventaResponseConDetallesNulosDevuelveListaVacia() throws Exception {
        Venta venta = new Venta(21);
        venta.setUsuario(usuario);
        venta.setDetalles(null);

        VentaResponse response = DtoMapper.toVentaResponse(venta);

        assertTrue(response.detalles().isEmpty());
    }
}
