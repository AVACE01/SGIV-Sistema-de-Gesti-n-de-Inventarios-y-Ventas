package com.examen.Proyecto2No.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.examen.Proyecto2No.Proyecto2NoApplication;
import com.examen.Proyecto2No.repository.ProductosRepository;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.MySQLContainer;

/**
 * Prueba de migración y backfill real (ADR-0014/ADR-0015): aplica V1–V3 sobre
 * una base limpia, inserta datos legados, aplica V4–V5 y valida que el mapeo
 * JPA de Hibernate (ddl-auto=validate) sea compatible con el esquema migrado.
 * Se omite automáticamente si Docker no está disponible.
 */
class MigrationBackfillIntegrationTest {

    private static MySQLContainer<?> mysql;

    @BeforeAll
    static void iniciarContenedor() {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable(),
                "Docker no disponible: prueba de migración con Testcontainers omitida.");
        mysql = new MySQLContainer<>("mysql:8.0.36")
                .withDatabaseName("examenproducto")
                .withUsername("test")
                .withPassword("test");
        mysql.start();
    }

    @AfterAll
    static void detenerContenedor() {
        if (mysql != null) {
            mysql.stop();
        }
    }

    private static Connection conectar() throws SQLException {
        return DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
    }

    private static void ejecutar(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static long consultarLong(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(sql)) {
            assertTrue(rs.next(), "La consulta no devolvió filas: " + sql);
            return rs.getLong(1);
        }
    }

    private static String consultarString(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery(sql)) {
            assertTrue(rs.next(), "La consulta no devolvió filas: " + sql);
            return rs.getString(1);
        }
    }

    @Test
    void migraV1V3ConDatosLegadosAplicaV4V5YValidaHibernate() throws Exception {
        Flyway.configure()
                .dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("3"))
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load()
                .migrate();

        try (Connection connection = conectar()) {
            assertEquals(3, consultarLong(connection, "SELECT COUNT(*) FROM roles"));
            assertEquals(10, consultarLong(connection, "SELECT COUNT(*) FROM permisos"));

            // Datos legados representativos de una BD anterior a multi-tenant/auditoría.
            ejecutar(connection,
                    "INSERT INTO usuarios (id_usuario, username, password, nombre, correo, telefono, id_rol, estado, requiere_cambio_password) "
                            + "VALUES (100, 'legacy_admin', '$2a$10$hashlegacy', 'Legacy Admin', 'legacy@example.com', '5559001', 1, 'Activo', 0)");
            ejecutar(connection,
                    "INSERT INTO tipos (id_tipo, nombre_tipo) VALUES (200, 'Legacy Tipo')");
            ejecutar(connection,
                    "INSERT INTO productos (id_producto, nombre, cantidad, id_tipo, precio) "
                            + "VALUES (300, 'Legacy Producto', 7, 200, 5.5)");
            ejecutar(connection,
                    "INSERT INTO ventas (id, fecha_registro, total, usuario_id) "
                            + "VALUES (400, NOW(6), 11.0, 100)");
            ejecutar(connection,
                    "INSERT INTO venta_detalle (id, cantidad, precio, id_producto, venta_id) "
                            + "VALUES (500, 2, 5.5, 300, 400)");
        }

        Flyway.configure()
                .dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
                .locations("classpath:db/migration")
                .target(MigrationVersion.LATEST)
                .load()
                .migrate();

        try (Connection connection = conectar()) {
            long negocioInicial = consultarLong(connection,
                    "SELECT id FROM negocios WHERE nombre = 'Negocio Principal'");
            assertTrue(negocioInicial > 0);
            assertEquals(1, consultarLong(connection, "SELECT COUNT(*) FROM negocios"));

            // Backfill de tenant_id en todas las entidades de negocio.
            assertEquals(negocioInicial,
                    consultarLong(connection, "SELECT tenant_id FROM usuarios WHERE id_usuario = 100"));
            assertEquals(negocioInicial,
                    consultarLong(connection, "SELECT tenant_id FROM productos WHERE id_producto = 300"));
            assertEquals(negocioInicial,
                    consultarLong(connection, "SELECT tenant_id FROM tipos WHERE id_tipo = 200"));
            assertEquals(negocioInicial,
                    consultarLong(connection, "SELECT tenant_id FROM ventas WHERE id = 400"));

            // tenant_id debe quedar NOT NULL en las cuatro tablas de negocio.
            assertEquals(4, consultarLong(connection,
                    "SELECT COUNT(*) FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND COLUMN_NAME = 'tenant_id' "
                            + "AND IS_NULLABLE = 'NO' AND TABLE_NAME IN ('usuarios','productos','tipos','ventas')"));

            // Auditoría base en filas legadas: created_at poblado, created_by de sistema (NULL).
            for (String tabla : new String[] {"negocios", "usuarios", "productos", "tipos", "ventas"}) {
                assertEquals(0, consultarLong(connection,
                        "SELECT COUNT(*) FROM " + tabla + " WHERE created_at IS NULL"));
                assertEquals(0, consultarLong(connection,
                        "SELECT COUNT(*) FROM " + tabla + " WHERE deleted_at IS NOT NULL"));
            }
            assertEquals(0, consultarLong(connection,
                    "SELECT COUNT(*) FROM usuarios WHERE created_by IS NOT NULL"));
            assertEquals(0, consultarLong(connection,
                    "SELECT COUNT(*) FROM productos WHERE created_by IS NOT NULL"));

            // Snapshot histórico del nombre del producto.
            assertEquals("Legacy Producto", consultarString(connection,
                    "SELECT nombre_producto FROM venta_detalle WHERE id = 500"));

            // Seed RBAC intacto y catálogo global sin tenant_id.
            assertEquals(3, consultarLong(connection, "SELECT COUNT(*) FROM roles"));
            assertEquals(10, consultarLong(connection, "SELECT COUNT(*) FROM permisos"));
            assertEquals(0, consultarLong(connection,
                    "SELECT COUNT(*) FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND COLUMN_NAME = 'tenant_id' "
                            + "AND TABLE_NAME IN ('roles','permisos','roles_permisos')"));

            // Índices compuestos (tenant_id, deleted_at).
            assertEquals(4, consultarLong(connection,
                    "SELECT COUNT(DISTINCT TABLE_NAME) FROM information_schema.STATISTICS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND INDEX_NAME LIKE 'idx_%_tenant_deleted'"));
        }

        // Hibernate debe validar el esquema migrado con el mapeo JPA real (ddl-auto=validate).
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(Proyecto2NoApplication.class)
                .web(WebApplicationType.SERVLET)
                .run("--server.port=0",
                        "--spring.profiles.active=prod",
                        "--spring.flyway.enabled=false",
                        "--spring.datasource.url=" + mysql.getJdbcUrl(),
                        "--spring.datasource.username=" + mysql.getUsername(),
                        "--spring.datasource.password=" + mysql.getPassword(),
                        "--spring.jpa.hibernate.ddl-auto=validate",
                        "--app.rate-limit.enabled=false",
                        "--spring.main.banner-mode=off")) {
            assertNotNull(context.getBean(ProductosRepository.class));
        }
    }
}
