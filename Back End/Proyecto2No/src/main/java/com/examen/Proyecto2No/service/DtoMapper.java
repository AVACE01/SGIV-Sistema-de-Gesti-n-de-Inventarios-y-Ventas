package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.PermisoResponse;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.dto.RolResponse;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.VentaDetalleResponse;
import com.examen.Proyecto2No.dto.VentaResponse;
import com.examen.Proyecto2No.entity.Permiso;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Rol;
import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.entity.Usuario;
import com.examen.Proyecto2No.entity.Venta;
import com.examen.Proyecto2No.entity.VentaDetalle;
import java.util.List;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static PermisoResponse toPermisoResponse(Permiso permiso) {
        if (permiso == null) {
            return null;
        }
        return new PermisoResponse(
                permiso.getIdPermiso(),
                permiso.getNombreClave(),
                permiso.getDescripcion()
        );
    }

    public static RolResponse toRolResponse(Rol rol) {
        if (rol == null) {
            return null;
        }
        List<PermisoResponse> permisos = rol.getPermisos() == null
                ? List.of()
                : rol.getPermisos().stream()
                        .map(DtoMapper::toPermisoResponse)
                        .toList();
        return new RolResponse(rol.getIdRol(), rol.getIdRol(), rol.getNombre(), permisos);
    }

    public static UsuarioResponse toUsuarioResponse(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        Integer idRol = usuario.getRol() != null ? usuario.getRol().getIdRol() : null;
        String rolNombre = usuario.getRol() != null ? usuario.getRol().getNombre() : null;
        return new UsuarioResponse(
                usuario.getIdUsuario(),
                usuario.getIdUsuario(),
                usuario.getUsername(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                idRol,
                rolNombre,
                toRolResponse(usuario.getRol()),
                usuario.getEstado(),
                usuario.getRequiereCambioPassword()
        );
    }

    public static LoginResponse toLoginResponse(Usuario usuario, String mensaje) {
        if (usuario == null) {
            return null;
        }
        Integer idRol = usuario.getRol() != null ? usuario.getRol().getIdRol() : null;
        String rolNombre = usuario.getRol() != null ? usuario.getRol().getNombre() : null;
        return new LoginResponse(
                usuario.getIdUsuario(),
                usuario.getIdUsuario(),
                usuario.getUsername(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                idRol,
                rolNombre,
                toRolResponse(usuario.getRol()),
                usuario.getEstado(),
                mensaje
        );
    }

    public static TipoResponse toTipoResponse(Tipos tipo) {
        if (tipo == null) {
            return null;
        }
        return new TipoResponse(tipo.getIdTipo(), tipo.getNombreTipo());
    }

    public static ProductoResponse toProductoResponse(Productos producto) {
        if (producto == null) {
            return null;
        }
        return new ProductoResponse(
                producto.getIdProducto(),
                producto.getNombre(),
                producto.getCantidad(),
                producto.getPrecio(),
                toTipoResponse(producto.getIdTipo())
        );
    }

    public static VentaDetalleResponse toVentaDetalleResponse(VentaDetalle detalle) {
        if (detalle == null) {
            return null;
        }
        String nombreSnapshot = detalle.getNombreProducto();
        if ((nombreSnapshot == null || nombreSnapshot.isBlank()) && detalle.getProducto() != null) {
            nombreSnapshot = detalle.getProducto().getNombre();
        }
        return new VentaDetalleResponse(
                detalle.getId(),
                toProductoResponse(detalle.getProducto()),
                nombreSnapshot,
                detalle.getPrecio(),
                detalle.getCantidad()
        );
    }

    public static VentaResponse toVentaResponse(Venta venta) {
        if (venta == null) {
            return null;
        }
        List<VentaDetalleResponse> detalles = venta.getDetalles() == null
                ? List.of()
                : venta.getDetalles().stream()
                        .map(DtoMapper::toVentaDetalleResponse)
                        .toList();
        return new VentaResponse(
                venta.getId(),
                toUsuarioResponse(venta.getUsuario()),
                venta.getFechaRegistro(),
                venta.getTotal(),
                detalles
        );
    }
}
