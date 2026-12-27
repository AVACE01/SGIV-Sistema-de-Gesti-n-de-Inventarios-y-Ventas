package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.ProductoRequest;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.repository.NegocioRepository;
import com.examen.Proyecto2No.repository.ProductosRepository;
import com.examen.Proyecto2No.repository.TiposRepository;
import com.examen.Proyecto2No.security.TenantContext;
import com.examen.Proyecto2No.security.UsuarioAutenticado;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductosServiceImp implements ProductosService {

    @Autowired
    private ProductosRepository repositorio;

    @Autowired
    private TiposRepository tiposRepository;

    @Autowired
    private NegocioRepository negocioRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar() {
        Integer tenantId = TenantContext.require();
        return repositorio.findAllByTenant_IdAndDeletedAtIsNull(tenantId).stream()
                .map(DtoMapper::toProductoResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponse listarId(int id) {
        Integer tenantId = TenantContext.require();
        return repositorio.findByIdProductoAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .map(DtoMapper::toProductoResponse)
                .orElse(null);
    }

    @Override
    @Transactional
    public ProductoResponse add(ProductoRequest producto) {
        Integer tenantId = TenantContext.require();
        Productos entidad = new Productos();
        entidad.setTenant(negocioRepository.getReferenceById(tenantId));
        aplicarDatos(entidad, producto, tenantId);
        return DtoMapper.toProductoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public ProductoResponse edit(int id, ProductoRequest producto) {
        Integer tenantId = TenantContext.require();
        Productos entidad = repositorio.findByIdProductoAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .orElse(null);
        if (entidad == null) {
            return null;
        }
        aplicarDatos(entidad, producto, tenantId);
        return DtoMapper.toProductoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public ProductoResponse delete(int id) {
        Integer tenantId = TenantContext.require();
        Productos producto = repositorio.findByIdProductoAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .orElse(null);
        if (producto == null) {
            return null;
        }
        producto.setDeletedAt(LocalDateTime.now());
        producto.setDeletedBy(obtenerUsuarioIdActual());
        return DtoMapper.toProductoResponse(repositorio.save(producto));
    }

    private void aplicarDatos(Productos producto, ProductoRequest request, Integer tenantId) {
        producto.setNombre(request.nombre());
        producto.setCantidad(request.cantidad());
        producto.setPrecio(request.precio());

        if (request.idTipo() != null && request.idTipo().idTipo() != null) {
            Integer idTipo = request.idTipo().idTipo();
            Tipos tipo = tiposRepository.findByIdTipoAndTenant_IdAndDeletedAtIsNull(idTipo, tenantId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Tipo no encontrado con ID: " + idTipo));
            producto.setIdTipo(tipo);
        }
    }

    private Integer obtenerUsuarioIdActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario.id();
        }
        return null;
    }
}
