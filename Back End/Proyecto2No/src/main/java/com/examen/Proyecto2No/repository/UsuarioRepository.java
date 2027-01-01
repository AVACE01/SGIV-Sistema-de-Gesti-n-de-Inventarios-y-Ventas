package com.examen.Proyecto2No.repository;

import com.examen.Proyecto2No.entity.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    /**
     * Global intencionalmente: solo para autenticación (login) donde aún no se
     * conoce el tenant. El login debe validar que el usuario no esté eliminado
     * y que su negocio esté operativo.
     */
    @EntityGraph(attributePaths = { "tenant", "rol", "rol.permisos" })
    Optional<Usuario> findByUsername(String username);

    @EntityGraph(attributePaths = { "tenant", "rol", "rol.permisos" })
    Optional<Usuario> findByUsernameAndDeletedAtIsNull(String username);

    /**
     * Global intencionalmente: correo tiene restricción UNIQUE global en V1.
     */
    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByCorreoAndDeletedAtIsNull(String correo);

    boolean existsByUsername(String username);

    boolean existsByCorreo(String correo);

    /**
     * Búsqueda segura por teléfono: puede devolver múltiples usuarios (incluso
     * entre distintos negocios) porque teléfono no tiene UNIQUE en V1.
     */
    List<Usuario> findAllByTelefonoAndDeletedAtIsNull(String telefono);

    /**
     * Consulta heredada de recuperación; el servicio debe preferir
     * {@link #findByCorreoAndDeletedAtIsNull(String)} y
     * {@link #findAllByTelefonoAndDeletedAtIsNull(String)} para evitar fallos
     * por teléfonos duplicados entre negocios (ADR-0014).
     */
    @Query("SELECT u FROM Usuario u WHERE u.deletedAt IS NULL AND (u.correo = :contacto OR u.telefono = :contacto)")
    Optional<Usuario> findByCorreoOrTelefono(@Param("contacto") String contacto);

    // Consultas aisladas por tenant (ADR-0014) y soft delete (ADR-0015)
    List<Usuario> findAllByTenant_IdAndDeletedAtIsNull(Integer tenantId);

    @EntityGraph(attributePaths = { "tenant", "rol", "rol.permisos" })
    Optional<Usuario> findByIdUsuarioAndTenant_Id(Integer idUsuario, Integer tenantId);

    @EntityGraph(attributePaths = { "tenant", "rol", "rol.permisos" })
    Optional<Usuario> findByIdUsuarioAndTenant_IdAndDeletedAtIsNull(Integer idUsuario, Integer tenantId);

    boolean existsByUsernameAndTenant_Id(String username, Integer tenantId);

    boolean existsByCorreoAndTenant_Id(String correo, Integer tenantId);
}
