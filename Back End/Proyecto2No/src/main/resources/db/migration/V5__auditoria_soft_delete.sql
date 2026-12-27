-- V5: auditoría JPA y borrado lógico (ADR-0015), idempotente.
-- Añade created_at, created_by, updated_at, updated_by, deleted_at y
-- deleted_by (INT NULL sin FK hacia usuarios) a negocios, usuarios, productos,
-- tipos y ventas.
-- venta_detalle hereda auditoría y soft delete de ventas (no duplica columnas);
-- se añade nombre_producto VARCHAR(100) NULL como snapshot histórico con backfill.
-- Crea índices compuestos (tenant_id, deleted_at) en las entidades de negocio.

-- =========================================================================
-- 1. negocios (ya tiene created_at desde V4)
-- =========================================================================

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'negocios' AND COLUMN_NAME = 'created_by');
SET @s = IF(@c = 0, 'ALTER TABLE negocios ADD COLUMN created_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'negocios' AND COLUMN_NAME = 'updated_at');
SET @s = IF(@c = 0, 'ALTER TABLE negocios ADD COLUMN updated_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'negocios' AND COLUMN_NAME = 'updated_by');
SET @s = IF(@c = 0, 'ALTER TABLE negocios ADD COLUMN updated_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'negocios' AND COLUMN_NAME = 'deleted_at');
SET @s = IF(@c = 0, 'ALTER TABLE negocios ADD COLUMN deleted_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'negocios' AND COLUMN_NAME = 'deleted_by');
SET @s = IF(@c = 0, 'ALTER TABLE negocios ADD COLUMN deleted_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- =========================================================================
-- 2. usuarios
-- =========================================================================

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'created_at');
SET @s = IF(@c = 0, 'ALTER TABLE usuarios ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'created_by');
SET @s = IF(@c = 0, 'ALTER TABLE usuarios ADD COLUMN created_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'updated_at');
SET @s = IF(@c = 0, 'ALTER TABLE usuarios ADD COLUMN updated_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'updated_by');
SET @s = IF(@c = 0, 'ALTER TABLE usuarios ADD COLUMN updated_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'deleted_at');
SET @s = IF(@c = 0, 'ALTER TABLE usuarios ADD COLUMN deleted_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'deleted_by');
SET @s = IF(@c = 0, 'ALTER TABLE usuarios ADD COLUMN deleted_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- =========================================================================
-- 3. productos
-- =========================================================================

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'created_at');
SET @s = IF(@c = 0, 'ALTER TABLE productos ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'created_by');
SET @s = IF(@c = 0, 'ALTER TABLE productos ADD COLUMN created_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'updated_at');
SET @s = IF(@c = 0, 'ALTER TABLE productos ADD COLUMN updated_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'updated_by');
SET @s = IF(@c = 0, 'ALTER TABLE productos ADD COLUMN updated_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'deleted_at');
SET @s = IF(@c = 0, 'ALTER TABLE productos ADD COLUMN deleted_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'deleted_by');
SET @s = IF(@c = 0, 'ALTER TABLE productos ADD COLUMN deleted_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- =========================================================================
-- 4. tipos
-- =========================================================================

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'created_at');
SET @s = IF(@c = 0, 'ALTER TABLE tipos ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'created_by');
SET @s = IF(@c = 0, 'ALTER TABLE tipos ADD COLUMN created_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'updated_at');
SET @s = IF(@c = 0, 'ALTER TABLE tipos ADD COLUMN updated_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'updated_by');
SET @s = IF(@c = 0, 'ALTER TABLE tipos ADD COLUMN updated_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'deleted_at');
SET @s = IF(@c = 0, 'ALTER TABLE tipos ADD COLUMN deleted_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND COLUMN_NAME = 'deleted_by');
SET @s = IF(@c = 0, 'ALTER TABLE tipos ADD COLUMN deleted_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- =========================================================================
-- 5. ventas
-- =========================================================================

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'created_at');
SET @s = IF(@c = 0, 'ALTER TABLE ventas ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'created_by');
SET @s = IF(@c = 0, 'ALTER TABLE ventas ADD COLUMN created_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'updated_at');
SET @s = IF(@c = 0, 'ALTER TABLE ventas ADD COLUMN updated_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'updated_by');
SET @s = IF(@c = 0, 'ALTER TABLE ventas ADD COLUMN updated_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'deleted_at');
SET @s = IF(@c = 0, 'ALTER TABLE ventas ADD COLUMN deleted_at DATETIME(6) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND COLUMN_NAME = 'deleted_by');
SET @s = IF(@c = 0, 'ALTER TABLE ventas ADD COLUMN deleted_by INT NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- =========================================================================
-- 6. venta_detalle: snapshot nombre_producto (sin columnas de auditoría propias)
-- =========================================================================

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta_detalle' AND COLUMN_NAME = 'nombre_producto');
SET @s = IF(@c = 0, 'ALTER TABLE venta_detalle ADD COLUMN nombre_producto VARCHAR(100) NULL', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

-- Backfill de nombre_producto desde productos.nombre
UPDATE venta_detalle vd
INNER JOIN productos p ON p.id_producto = vd.id_producto
SET vd.nombre_producto = p.nombre
WHERE vd.nombre_producto IS NULL;

-- Backfill defensivo de created_at en filas existentes (created_by permanece NULL = sistema/bootstrap)
UPDATE negocios  SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;
UPDATE usuarios  SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;
UPDATE productos SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;
UPDATE tipos     SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;
UPDATE ventas    SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;

-- =========================================================================
-- 7. Índices compuestos (tenant_id, deleted_at) en entidades de negocio
-- =========================================================================

SET @idx = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND INDEX_NAME = 'idx_usuarios_tenant_deleted');
SET @s = IF(@idx = 0, 'ALTER TABLE usuarios ADD INDEX idx_usuarios_tenant_deleted (tenant_id, deleted_at)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @idx = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND INDEX_NAME = 'idx_productos_tenant_deleted');
SET @s = IF(@idx = 0, 'ALTER TABLE productos ADD INDEX idx_productos_tenant_deleted (tenant_id, deleted_at)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @idx = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipos' AND INDEX_NAME = 'idx_tipos_tenant_deleted');
SET @s = IF(@idx = 0, 'ALTER TABLE tipos ADD INDEX idx_tipos_tenant_deleted (tenant_id, deleted_at)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;

SET @idx = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas' AND INDEX_NAME = 'idx_ventas_tenant_deleted');
SET @s = IF(@idx = 0, 'ALTER TABLE ventas ADD INDEX idx_ventas_tenant_deleted (tenant_id, deleted_at)', 'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
