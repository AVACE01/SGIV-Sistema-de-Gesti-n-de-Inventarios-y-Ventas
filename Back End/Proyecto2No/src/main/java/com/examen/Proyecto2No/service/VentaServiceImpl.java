package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.VentaDetalleRequest;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.entity.Venta;
import com.examen.Proyecto2No.entity.VentaDetalle;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.ProductosRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.repository.VentaRepository;
import com.examen.Proyecto2No.security.TenantContext;
import com.examen.Proyecto2No.security.UsuarioAutenticado;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VentaServiceImpl implements VentaService {

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private ProductosRepository productosRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private NegocioRepository negocioRepository;

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarVentas() {
        Integer tenantId = TenantContext.require();
        return ventaRepository.findAllByTenant_IdAndDeletedAtIsNullOrderByFechaRegistroDesc(tenantId).stream()
                .map(DtoMapper::toVentaResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VentaResponse> obtenerPorId(Integer id) {
        Integer tenantId = TenantContext.require();
        return ventaRepository.findByIdAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .map(DtoMapper::toVentaResponse);
    }

    @Override
    @Transactional
    public VentaResponse registrarVenta(VentaRequest request) {
        if (request == null || request.detalles() == null || request.detalles().isEmpty()) {
            throw new IllegalArgumentException("La venta debe contener al menos un producto.");
        }

        Integer tenantId = TenantContext.require();
        Integer usuarioId = obtenerUsuarioIdActual();
        if (usuarioId == null) {
            throw new IllegalStateException("No hay un usuario autenticado para registrar la venta.");
        }

        // ADR-0014: nunca confiar en request.usuarioId(); usar siempre el usuario
        // autenticado del JWT perteneciente al tenant actual.
        Usuario usuario = usuarioRepository.findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(usuarioId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado en el negocio."));

        Venta venta = new Venta();
        venta.setUsuario(usuario);
        venta.setTenant(negocioRepository.getReferenceById(tenantId));
        venta.setFechaRegistro(LocalDateTime.now());

        double totalCalculado = 0.0;

        for (VentaDetalleRequest detalleRequest : request.detalles()) {
            if (detalleRequest.idProducto() == null) {
                throw new IllegalArgumentException("ID de producto inválido.");
            }

            if (detalleRequest.cantidad() == null || detalleRequest.cantidad() <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
            }

            Productos producto = productosRepository
                    .findByIdProductoAndTenant_IdAndDeletedAtIsNull(detalleRequest.idProducto(), tenantId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Producto no encontrado con ID: " + detalleRequest.idProducto()));

            // Validación de stock disponible
            int stockActual = producto.getCantidad() != null ? producto.getCantidad() : 0;
            if (stockActual < detalleRequest.cantidad()) {
                throw new IllegalArgumentException("Stock insuficiente para el producto '" + producto.getNombre()
                        + "'. Stock disponible: " + stockActual + ", Solicitado: " + detalleRequest.cantidad());
            }

            // Descuento de stock en inventario
            producto.setCantidad(stockActual - detalleRequest.cantidad());
            productosRepository.save(producto);

            // Precio unitario
            double precioUnitario = detalleRequest.precio() != null && detalleRequest.precio() > 0
                    ? detalleRequest.precio()
                    : (producto.getPrecio() != null ? producto.getPrecio() : 0.0);

            VentaDetalle detalle = new VentaDetalle();
            detalle.setVenta(venta);
            detalle.setProducto(producto);
            // ADR-0015: snapshot del nombre para preservar historial tras soft delete
            detalle.setNombreProducto(producto.getNombre());
            detalle.setPrecio(precioUnitario);
            detalle.setCantidad(detalleRequest.cantidad());

            venta.addDetalle(detalle);

            totalCalculado += (precioUnitario * detalleRequest.cantidad());
        }

        // Redondeo a 2 decimales
        venta.setTotal(Math.round(totalCalculado * 100.0) / 100.0);

        return DtoMapper.toVentaResponse(ventaRepository.save(venta));
    }

    @Override
    @Transactional
    public void eliminarVenta(Integer id) {
        Integer tenantId = TenantContext.require();
        // Al filtrar por tenant y deletedAtIsNull, si es ajena o ya fue eliminada
        // lanza IllegalArgumentException (mapeado a 404 en VentaController) y el
        // stock solo se restaura una única vez (ADR-0015).
        Venta venta = ventaRepository.findByIdAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + id));

        // Devolver el stock a los productos del mismo tenant (incluye históricos)
        if (venta.getDetalles() != null) {
            for (VentaDetalle detalle : venta.getDetalles()) {
                if (detalle.getProducto() != null) {
                    Integer idProducto = detalle.getProducto().getIdProducto();
                    Productos prod = productosRepository.findByIdProductoAndTenant_Id(idProducto, tenantId)
                            .orElse(detalle.getProducto());
                    int stock = prod.getCantidad() != null ? prod.getCantidad() : 0;
                    prod.setCantidad(stock + detalle.getCantidad());
                    productosRepository.save(prod);
                }
            }
        }

        venta.setDeletedAt(LocalDateTime.now());
        venta.setDeletedBy(obtenerUsuarioIdActual());
        ventaRepository.save(venta);
    }

    private Integer obtenerUsuarioIdActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario.id();
        }
        return null;
    }
}
