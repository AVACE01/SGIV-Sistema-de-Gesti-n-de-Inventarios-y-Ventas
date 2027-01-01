package com.examen.Proyecto2No.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.VentaDetalleRequest;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.entity.Negocio;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.entity.Venta;
import com.examen.Proyecto2No.entity.VentaDetalle;
import com.examen.Proyecto2No.exception.CuentaBloqueadaException;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.ProductosRepository;
import com.examen.Proyecto2No.repository.RecuperacionPasswordRepository;
import com.examen.Proyecto2No.repository.RolRepository;
import com.examen.Proyecto2No.repository.TiposRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.repository.VentaRepository;
import com.examen.Proyecto2No.security.LoginAttemptService;
import com.examen.Proyecto2No.security.TenantContext;
import com.examen.Proyecto2No.security.UsuarioAutenticado;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class MultiTenantServicesUnitTest {

    @AfterEach
    void limpiarContextos() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    private void autenticar(int userId, int tenantId, String username, String rol) {
        TenantContext.set(tenantId);
        UsuarioAutenticado principal = new UsuarioAutenticado(userId, username, tenantId, rol, Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private static void inyectar(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Test
    void tipoConProductosActivosRechazaEliminacion() throws Exception {
        TiposRepository tiposRepo = mock(TiposRepository.class);
        ProductosRepository prodRepo = mock(ProductosRepository.class);
        NegocioRepository negocioRepo = mock(NegocioRepository.class);

        TipoServiceImp service = new TipoServiceImp();
        inyectar(service, "repositorio", tiposRepo);
        inyectar(service, "productosRepository", prodRepo);
        inyectar(service, "negocioRepository", negocioRepo);

        autenticar(1, 10, "adminA", "Administrador");
        Tipos tipo = new Tipos(5, "Bebidas");
        when(tiposRepo.findByIdTipoAndTenant_IdAndDeletedAtIsNull(5, 10)).thenReturn(Optional.of(tipo));
        when(prodRepo.existsByIdTipo_IdTipoAndTenant_IdAndDeletedAtIsNull(5, 10)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service.delete(5));
        verify(tiposRepo, never()).delete(any());
        verify(tiposRepo, never()).save(any());
    }

    @Test
    void productoAjenoDevuelveNullYDeleteHaceSoftDelete() throws Exception {
        ProductosRepository prodRepo = mock(ProductosRepository.class);
        TiposRepository tiposRepo = mock(TiposRepository.class);
        NegocioRepository negocioRepo = mock(NegocioRepository.class);

        ProductosServiceImp service = new ProductosServiceImp();
        inyectar(service, "repositorio", prodRepo);
        inyectar(service, "tiposRepository", tiposRepo);
        inyectar(service, "negocioRepository", negocioRepo);

        autenticar(2, 10, "adminA", "Administrador");
        when(prodRepo.findByIdProductoAndTenant_IdAndDeletedAtIsNull(99, 10)).thenReturn(Optional.empty());
        assertNull(service.listarId(99));

        Productos prod = new Productos(7, "Arroz");
        when(prodRepo.findByIdProductoAndTenant_IdAndDeletedAtIsNull(7, 10)).thenReturn(Optional.of(prod));
        when(prodRepo.save(any(Productos.class))).thenAnswer(inv -> inv.getArgument(0));

        assertNotNull(service.delete(7));
        assertNotNull(prod.getDeletedAt());
        assertEquals(2, prod.getDeletedBy());
        verify(prodRepo, never()).delete(any());
    }

    @Test
    void usuarioAdminNoPuedeCrearOtroAdminYLoginExcluyeNegocioInactivo() {
        UsuarioRepository usuarioRepo = mock(UsuarioRepository.class);
        RolRepository rolRepo = mock(RolRepository.class);
        NegocioRepository negocioRepo = mock(NegocioRepository.class);
        RecuperacionPasswordRepository recRepo = mock(RecuperacionPasswordRepository.class);
        LoginAttemptService loginAttempt = mock(LoginAttemptService.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

        UsuarioServiceImpl service = new UsuarioServiceImpl(
                usuarioRepo, rolRepo, negocioRepo, recRepo,
                mock(EmailService.class), mock(WhatsAppService.class),
                encoder, loginAttempt, new PasswordPolicy(8, true, true, true),
                false, 5, 15);

        autenticar(1, 10, "adminA", "Administrador");
        UsuarioRequest reqAdmin = new UsuarioRequest(
                "otroAdmin", "Segura123", "Otro", "otro@example.com", "555", 1, "Activo");
        assertThrows(IllegalArgumentException.class, () -> service.registrar(reqAdmin));

        Negocio negocioInactivo = new Negocio("Cerrado");
        negocioInactivo.setId(20);
        negocioInactivo.setActivo(false);
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(8);
        usuario.setUsername("juan");
        usuario.setPassword(encoder.encode("Segura123"));
        usuario.setEstado("Activo");
        usuario.setRol(new Rol(1, "Administrador"));
        usuario.setTenant(negocioInactivo);

        when(usuarioRepo.findByUsername("juan")).thenReturn(Optional.of(usuario));
        assertThrows(CuentaBloqueadaException.class, () -> service.login("juan", "Segura123"));
    }

    @Test
    void ventaUsaUsuarioAutenticadoGuardaSnapshotYRestauraStockUnaVez() throws Exception {
        VentaRepository ventaRepo = mock(VentaRepository.class);
        ProductosRepository prodRepo = mock(ProductosRepository.class);
        UsuarioRepository usuarioRepo = mock(UsuarioRepository.class);
        NegocioRepository negocioRepo = mock(NegocioRepository.class);

        VentaServiceImpl service = new VentaServiceImpl();
        inyectar(service, "ventaRepository", ventaRepo);
        inyectar(service, "productosRepository", prodRepo);
        inyectar(service, "usuarioRepository", usuarioRepo);
        inyectar(service, "negocioRepository", negocioRepo);

        autenticar(5, 10, "vendedor", "Empleado");
        Negocio negocio = new Negocio("Tienda A");
        negocio.setId(10);
        Usuario autenticado = new Usuario();
        autenticado.setIdUsuario(5);
        autenticado.setUsername("vendedor");
        autenticado.setTenant(negocio);
        autenticado.setRol(new Rol(3, "Empleado"));

        Productos prod = new Productos(3, "Leche Entera");
        prod.setCantidad(10);
        prod.setPrecio(20.0);
        prod.setTenant(negocio);

        when(usuarioRepo.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(5, 10)).thenReturn(Optional.of(autenticado));
        when(negocioRepo.getReferenceById(10)).thenReturn(negocio);
        when(prodRepo.findByIdProductoAndTenant_IdAndDeletedAtIsNull(3, 10)).thenReturn(Optional.of(prod));
        when(ventaRepo.save(any(Venta.class))).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            v.setId(100);
            return v;
        });

        // Pasa usuarioId falso (999) que debe ser ignorado
        VentaRequest request = new VentaRequest(999, List.of(new VentaDetalleRequest(3, 2, 20.0)));
        var resp = service.registrarVenta(request);

        assertEquals(8, prod.getCantidad());
        assertEquals("Leche Entera", resp.detalles().get(0).nombreProducto());
        verify(usuarioRepo, never()).findById(999);

        // Soft delete: primera vez restaura stock, segunda vez lanza IllegalArgumentException (404)
        Venta ventaGuardada = new Venta(100);
        VentaDetalle det = new VentaDetalle(1);
        det.setProducto(prod);
        det.setCantidad(2);
        ventaGuardada.addDetalle(det);
        when(ventaRepo.findByIdAndTenant_IdAndDeletedAtIsNull(100, 10))
                .thenReturn(Optional.of(ventaGuardada))
                .thenReturn(Optional.empty());
        when(prodRepo.findByIdProductoAndTenant_Id(3, 10)).thenReturn(Optional.of(prod));

        service.eliminarVenta(100);
        assertEquals(10, prod.getCantidad());
        assertNotNull(ventaGuardada.getDeletedAt());
        assertEquals(5, ventaGuardada.getDeletedBy());
        verify(ventaRepo, never()).delete(any());

        assertThrows(IllegalArgumentException.class, () -> service.eliminarVenta(100));
        assertEquals(10, prod.getCantidad());
    }

    @Test
    void recuperarPorTelefonoDuplicadoNoEmiteCodigo() {
        UsuarioRepository usuarioRepo = mock(UsuarioRepository.class);
        RecuperacionPasswordRepository recRepo = mock(RecuperacionPasswordRepository.class);
        EmailService emailService = mock(EmailService.class);
        WhatsAppService whatsAppService = mock(WhatsAppService.class);

        UsuarioServiceImpl service = new UsuarioServiceImpl(
                usuarioRepo, mock(RolRepository.class), mock(NegocioRepository.class), recRepo,
                emailService, whatsAppService, new BCryptPasswordEncoder(4),
                mock(LoginAttemptService.class), new PasswordPolicy(8, true, true, true),
                false, 5, 15);

        when(usuarioRepo.findByCorreoAndDeletedAtIsNull("5551234")).thenReturn(Optional.empty());
        when(usuarioRepo.findAllByTelefonoAndDeletedAtIsNull("5551234"))
                .thenReturn(List.of(new Usuario(), new Usuario()));

        service.solicitarCodigoRecuperacion("5551234");
        verify(recRepo, never()).save(any());
        verify(whatsAppService, never()).enviarCodigoRecuperacion(any(), any());
    }
}
