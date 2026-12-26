package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByCorreo(String correo);

    @Query("SELECT u FROM Usuario u WHERE u.correo = :contacto OR u.telefono = :contacto")
    Optional<Usuario> findByCorreoOrTelefono(@Param("contacto") String contacto);
}
