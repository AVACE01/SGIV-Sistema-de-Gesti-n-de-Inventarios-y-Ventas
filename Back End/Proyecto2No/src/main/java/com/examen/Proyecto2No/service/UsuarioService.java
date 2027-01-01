package com.examen.Proyecto2No.service;

import com.examen.Proyecto2No.dto.LoginResponse;
import com.examen.Proyecto2No.dto.MensajeResponse;
import com.examen.Proyecto2No.dto.RolResponse;
import com.examen.Proyecto2No.dto.UsuarioRequest;
import com.examen.Proyecto2No.dto.UsuarioResponse;
import com.examen.Proyecto2No.dto.UsuarioUpdateRequest;
import java.util.List;
import java.util.Optional;

public interface UsuarioService {

    UsuarioResponse registrar(UsuarioRequest request);

    UsuarioResponse registrarNegocioYAdmin(UsuarioRequest request);

    Optional<LoginResponse> login(String username, String password);

    boolean cambiarPasswordPorContacto(String contacto, String nuevaPassword);

    void validarDuplicados(String username, String correo);

    // Flujo en dos pasos de recuperación de contraseña
    void solicitarCodigoRecuperacion(String contacto);

    boolean validarCodigoRecuperacion(String contacto, String codigo);

    boolean restablecerPasswordConCodigo(String contacto, String codigo, String nuevaPassword);

    // Gestión de usuarios
    List<UsuarioResponse> listarUsuarios();

    List<RolResponse> listarRoles();

    Optional<UsuarioResponse> buscarPorId(int id);

    Optional<UsuarioResponse> actualizarUsuario(int id, UsuarioUpdateRequest request);

    Optional<MensajeResponse> cambiarEstado(int id, String estado);

    Optional<MensajeResponse> resetPassword(int id, String nuevaPassword);

    boolean eliminarUsuario(int id);
}
