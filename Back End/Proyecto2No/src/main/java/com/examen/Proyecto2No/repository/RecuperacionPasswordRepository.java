package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.RecuperacionPassword;
import com.examen.Proyecto2No.entity.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RecuperacionPasswordRepository extends JpaRepository<RecuperacionPassword, Integer> {

    Optional<RecuperacionPassword> findTopByUsuarioAndUsadoFalseOrderByFechaExpiracionDesc(Usuario usuario);

    Optional<RecuperacionPassword> findTopByUsuario_IdUsuarioAndUsuario_Tenant_IdAndUsadoFalseOrderByFechaExpiracionDesc(
            Integer idUsuario, Integer tenantId);
}
