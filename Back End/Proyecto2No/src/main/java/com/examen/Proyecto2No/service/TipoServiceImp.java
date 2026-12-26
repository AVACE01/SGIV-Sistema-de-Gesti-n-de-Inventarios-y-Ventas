package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.TipoResponse;
import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.repository.TiposRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TipoServiceImp implements TiposService {

    @Autowired
    private TiposRepository repositorio;

    @Override
    @Transactional(readOnly = true)
    public List<TipoResponse> listar() {
        return repositorio.findAll().stream()
                .map(DtoMapper::toTipoResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TipoResponse listarId(int id) {
        return repositorio.findById(id)
                .map(DtoMapper::toTipoResponse)
                .orElse(null);
    }

    @Override
    @Transactional
    public TipoResponse add(TipoRequest tipo) {
        Tipos entidad = new Tipos();
        entidad.setNombreTipo(tipo.nombreTipo());
        return DtoMapper.toTipoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public TipoResponse edit(int id, TipoRequest tipo) {
        Tipos entidad = new Tipos();
        entidad.setIdTipo(id);
        entidad.setNombreTipo(tipo.nombreTipo());
        return DtoMapper.toTipoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public TipoResponse delete(int id) {
        Tipos tipo = repositorio.findById(id).orElse(null);
        if (tipo != null) {
            repositorio.delete(tipo);
        }
        return DtoMapper.toTipoResponse(tipo);
    }
}
