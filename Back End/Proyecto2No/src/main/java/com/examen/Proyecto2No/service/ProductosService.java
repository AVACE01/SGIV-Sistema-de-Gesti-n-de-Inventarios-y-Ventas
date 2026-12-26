package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.ProductoRequest;
import com.examen.Proyecto2No.dto.ProductoResponse;
import java.util.List;

public interface ProductosService {

    List<ProductoResponse> listar();

    ProductoResponse listarId(int id);

    ProductoResponse add(ProductoRequest producto);

    ProductoResponse edit(int id, ProductoRequest producto);

    ProductoResponse delete(int id);
}
