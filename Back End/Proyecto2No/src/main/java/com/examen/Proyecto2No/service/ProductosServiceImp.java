package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.ProductoRequest;
import com.examen.Proyecto2No.dto.ProductoResponse;
import com.examen.Proyecto2No.entity.Productos;
import com.examen.Proyecto2No.entity.Tipos;
import com.examen.Proyecto2No.repository.ProductosRepository;
import com.examen.Proyecto2No.repository.TiposRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductosServiceImp implements ProductosService {

    @Autowired
    private ProductosRepository repositorio;

    @Autowired
    private TiposRepository tiposRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar() {
        return repositorio.findAll().stream()
                .map(DtoMapper::toProductoResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponse listarId(int id) {
        return repositorio.findById(id)
                .map(DtoMapper::toProductoResponse)
                .orElse(null);
    }

    @Override
    @Transactional
    public ProductoResponse add(ProductoRequest producto) {
        Productos entidad = aEntidad(producto);
        return DtoMapper.toProductoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public ProductoResponse edit(int id, ProductoRequest producto) {
        Productos entidad = aEntidad(producto);
        entidad.setIdProducto(id);
        return DtoMapper.toProductoResponse(repositorio.save(entidad));
    }

    @Override
    @Transactional
    public ProductoResponse delete(int id) {
        Productos producto = repositorio.findById(id).orElse(null);
        if (producto != null) {
            repositorio.delete(producto);
        }
        return DtoMapper.toProductoResponse(producto);
    }

    private Productos aEntidad(ProductoRequest request) {
        Productos producto = new Productos();
        producto.setNombre(request.nombre());
        producto.setCantidad(request.cantidad());
        producto.setPrecio(request.precio());

        if (request.idTipo() != null && request.idTipo().idTipo() != null) {
            Tipos tipo = tiposRepository.findById(request.idTipo().idTipo())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Tipo no encontrado con ID: " + request.idTipo().idTipo()));
            producto.setIdTipo(tipo);
        }
        return producto;
    }
}
