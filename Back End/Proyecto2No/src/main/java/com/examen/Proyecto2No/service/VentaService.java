package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.VentaRequest;
import com.examen.Proyecto2No.dto.VentaResponse;
import java.util.List;
import java.util.Optional;

public interface VentaService {
    List<VentaResponse> listarVentas();
    Optional<VentaResponse> obtenerPorId(Integer id);
    VentaResponse registrarVenta(VentaRequest request);
    void eliminarVenta(Integer id);
}
