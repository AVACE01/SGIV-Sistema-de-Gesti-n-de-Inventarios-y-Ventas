-- V4: aislamiento multi-tenant (ADR-0014), idempotente.
-- Crea la tabla negocios, inserta el negocio inicial para backfill y añade
-- tenant_id (INT NOT NULL, índice y FK hacia negocios.id) en usuarios,
-- productos, tipos y ventas. Los roles, permisos y roles_permisos permanecen
-- globales. venta_detalle hereda el tenant vía ventas.

CREATE TABLE IF NOT EXISTS negocios (
  id INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(120) NOT NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_negocios_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Negocio inicial para backfill de datos existentes (idempotente)
INSERT IGNORE INTO negocios (nombre, activo)
VALUES ('Negocio Principal', 1);

SET @tenant_inicial_id = (
  SELECT id FROM negocios ORDER BY id ASC LIMIT 1
);

-- =========================================================================
-- 1. Añadir columna tenant_id INT NULL (si no existe)
-- =========================================================================

-- usuarios.tenant_id
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'tenant_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE usuarios ADD COLUMN tenant_id INT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- productos.tenant_id
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'tenant_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE productos ADD COLUMN tenant_id INT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- tipos.tenant_id
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'tenant_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE tipos ADD COLUMN tenant_id INT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ventas.tenant_id
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'tenant_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE ventas ADD COLUMN tenant_id INT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =========================================================================
-- 2. Backfill de datos existentes al negocio inicial
-- =========================================================================

UPDATE usuarios  SET tenant_id = @tenant_inicial_id WHERE tenant_id IS NULL;
UPDATE productos SET tenant_id = @tenant_inicial_id WHERE tenant_id IS NULL;
UPDATE tipos     SET tenant_id = @tenant_inicial_id WHERE tenant_id IS NULL;
UPDATE ventas    SET tenant_id = @tenant_inicial_id WHERE tenant_id IS NULL;

-- =========================================================================
-- 3. Pasar tenant_id a NOT NULL
-- =========================================================================

ALTER TABLE usuarios  MODIFY COLUMN tenant_id INT NOT NULL;
ALTER TABLE productos MODIFY COLUMN tenant_id INT NOT NULL;
ALTER TABLE tipos     MODIFY COLUMN tenant_id INT NOT NULL;
ALTER TABLE ventas    MODIFY COLUMN tenant_id INT NOT NULL;

-- =========================================================================
-- 4. Crear índices por tenant_id (si no existen)
-- =========================================================================

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND INDEX_NAME = 'idx_usuarios_tenant'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE usuarios ADD INDEX idx_usuarios_tenant (tenant_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND INDEX_NAME = 'idx_productos_tenant'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE productos ADD INDEX idx_productos_tenant (tenant_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND INDEX_NAME = 'idx_tipos_tenant'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE tipos ADD INDEX idx_tipos_tenant (tenant_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND INDEX_NAME = 'idx_ventas_tenant'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE ventas ADD INDEX idx_ventas_tenant (tenant_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =========================================================================
-- 5. Crear claves foráneas tenant_id -> negocios(id) (si no existen)
-- =========================================================================

SET @fk_exists = (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios'
    AND CONSTRAINT_NAME = 'fk_usuarios_tenant' AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);
SET @sql = IF(@fk_exists = 0,
  'ALTER TABLE usuarios ADD CONSTRAINT fk_usuarios_tenant FOREIGN KEY (tenant_id) REFERENCES negocios (id) ON UPDATE CASCADE',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_exists = (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
    AND CONSTRAINT_NAME = 'fk_productos_tenant' AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);
SET @sql = IF(@fk_exists = 0,
  'ALTER TABLE productos ADD CONSTRAINT fk_productos_tenant FOREIGN KEY (tenant_id) REFERENCES negocios (id) ON UPDATE CASCADE',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_exists = (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos'
    AND CONSTRAINT_NAME = 'fk_tipos_tenant' AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);
SET @sql = IF(@fk_exists = 0,
  'ALTER TABLE tipos ADD CONSTRAINT fk_tipos_tenant FOREIGN KEY (tenant_id) REFERENCES negocios (id) ON UPDATE CASCADE',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_exists = (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
    AND CONSTRAINT_NAME = 'fk_ventas_tenant' AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);
SET @sql = IF(@fk_exists = 0,
  'ALTER TABLE ventas ADD CONSTRAINT fk_ventas_tenant FOREIGN KEY (tenant_id) REFERENCES negocios (id) ON UPDATE CASCADE',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
