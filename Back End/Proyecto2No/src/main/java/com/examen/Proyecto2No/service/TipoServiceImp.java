package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.TipoResponse;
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
public class TipoServiceImp implements TiposService {

    @Autowired
    private TiposRepository repositorio;

    @Autowired
    private ProductosRepository productosRepository;

    @Autowired
    private NegocioRepository negocioRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TipoResponse> listar() {
        Integer tenantId = TenantContext.require();
        return repositorio.findAllByTenant_IdAndDeletedAtIsNull(tenantId).stream()
                .map(DtoMapper::toTipoResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TipoResponse listarId(int id) {
        Integer tenantId = TenantContext.require();
        return repositorio.findByIdTipoAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .map(DtoMapper::toTipoResponse)
                .orElse(null);
    }

    @Override
    @Transactional
    public TipoResponse add(TipoRequest tipo) {
        Integer tenantId = TenantContext.require();
        Tipos entidad = new Tipos();
        entidad.setNombreTipo(tipo.nombreTipo());
        entidad.setTenant(negocioRepository.getReferenceById(tenantId));
        return DtoMapper.toTipoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public TipoResponse edit(int id, TipoRequest tipo) {
        Integer tenantId = TenantContext.require();
        Tipos entidad = repositorio.findByIdTipoAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .orElse(null);
        if (entidad == null) {
            return null;
        }
        entidad.setNombreTipo(tipo.nombreTipo());
        return DtoMapper.toTipoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public TipoResponse delete(int id) {
        Integer tenantId = TenantContext.require();
        Tipos tipo = repositorio.findByIdTipoAndTenant_IdAndDeletedAtIsNull(id, tenantId)
                .orElse(null);
        if (tipo == null) {
            return null;
        }
        if (productosRepository.existsByIdTipo_IdTipoAndTenant_IdAndDeletedAtIsNull(id, tenantId)) {
            throw new IllegalArgumentException(
                    "No se puede eliminar el tipo porque tiene productos activos asociados.");
        }
        tipo.setDeletedAt(LocalDateTime.now());
        tipo.setDeletedBy(obtenerUsuarioIdActual());
        return DtoMapper.toTipoResponse(repositorio.save(tipo));
    }

    private Integer obtenerUsuarioIdActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario.id();
        }
        return null;
    }
}
