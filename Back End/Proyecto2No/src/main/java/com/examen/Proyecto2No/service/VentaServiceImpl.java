package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.VentaDetalleRequest;
import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.entity.Venta;
import com.examen.Proyecto2No.entity.VentaDetalle;
import com.examen.Proyecto2No.repository.ProductosRepository;
import com.examen.Proyecto2No.repository.UsuarioRepository;
import com.examen.Proyecto2No.repository.VentaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarVentas() {
        return ventaRepository.findAllByOrderByFechaRegistroDesc().stream()
                .map(DtoMapper::toVentaResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VentaResponse> obtenerPorId(Integer id) {
        return ventaRepository.findById(id).map(DtoMapper::toVentaResponse);
    }

    @Override
    @Transactional
    public VentaResponse registrarVenta(VentaRequest request) {
        if (request == null || request.detalles() == null || request.detalles().isEmpty()) {
            throw new IllegalArgumentException("La venta debe contener al menos un producto.");
        }

        if (request.usuarioId() == null) {
            throw new IllegalArgumentException("El identificador del usuario que registra la venta es requerido.");
        }

        Usuario usuario = usuarioRepository.findById(request.usuarioId())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + request.usuarioId()));

        Venta venta = new Venta();
        venta.setUsuario(usuario);
        venta.setFechaRegistro(LocalDateTime.now());

        double totalCalculado = 0.0;

        for (VentaDetalleRequest detalleRequest : request.detalles()) {
            if (detalleRequest.idProducto() == null) {
                throw new IllegalArgumentException("ID de producto inválido.");
            }

            if (detalleRequest.cantidad() == null || detalleRequest.cantidad() <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
            }

            Productos producto = productosRepository.findById(detalleRequest.idProducto())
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
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada con ID: " + id));

        // Devolver el stock a los productos
        if (venta.getDetalles() != null) {
            for (VentaDetalle detalle : venta.getDetalles()) {
                if (detalle.getProducto() != null) {
                    Productos prod = detalle.getProducto();
                    int stock = prod.getCantidad() != null ? prod.getCantidad() : 0;
                    prod.setCantidad(stock + detalle.getCantidad());
                    productosRepository.save(prod);
                }
            }
        }

        ventaRepository.delete(venta);
    }
}
