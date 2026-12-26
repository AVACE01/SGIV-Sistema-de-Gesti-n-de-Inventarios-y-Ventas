package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.TipoRequest;
import com.examen.Proyecto2No.dto.TipoResponse;
import java.util.List;

public interface TiposService {

    List<TipoResponse> listar();

    TipoResponse listarId(int id);

    TipoResponse add(TipoRequest tipo);

    TipoResponse edit(int id, TipoRequest tipo);

    TipoResponse delete(int id);
}
