-- V2: columnas de recuperación segura (hash BCrypt e intentos) de forma
-- idempotente. En BD limpias V1 crea la tabla sin estas columnas y aquí se
-- añaden; en BD locales existentes ya existen y no se hace nada.

SET @existe_codigo_hash = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'recuperacion_password'
    AND COLUMN_NAME = 'codigo_hash'
);
SET @sql_codigo_hash = IF(
  @existe_codigo_hash = 0,
  'ALTER TABLE recuperacion_password ADD COLUMN codigo_hash VARCHAR(100) DEFAULT NULL',
  'SELECT 1'
);
PREPARE stmt_codigo_hash FROM @sql_codigo_hash;
EXECUTE stmt_codigo_hash;
DEALLOCATE PREPARE stmt_codigo_hash;

SET @existe_intentos = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'recuperacion_password'
    AND COLUMN_NAME = 'intentos'
);
SET @sql_intentos = IF(
  @existe_intentos = 0,
  'ALTER TABLE recuperacion_password ADD COLUMN intentos INT DEFAULT 0',
  'SELECT 1'
);
PREPARE stmt_intentos FROM @sql_intentos;
EXECUTE stmt_intentos;
DEALLOCATE PREPARE stmt_intentos;
