-- V1: esquema inicial completo de la aplicación (idempotente).
-- En una BD limpia crea todas las tablas; sobre una BD local existente no
-- modifica las que ya existen y Flyway aplica baseline automático en v0.

CREATE TABLE IF NOT EXISTS roles (
  id_rol INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(50) NOT NULL,
  PRIMARY KEY (id_rol),
  UNIQUE KEY uk_roles_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS permisos (
  id_permiso INT NOT NULL AUTO_INCREMENT,
  nombre_clave VARCHAR(100) NOT NULL,
  descripcion VARCHAR(255) NOT NULL,
  PRIMARY KEY (id_permiso),
  UNIQUE KEY uk_permisos_nombre_clave (nombre_clave)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS roles_permisos (
  id_rol INT NOT NULL,
  id_permiso INT NOT NULL,
  PRIMARY KEY (id_rol, id_permiso),
  KEY fk_rp_permiso (id_permiso),
  CONSTRAINT fk_rp_rol FOREIGN KEY (id_rol) REFERENCES roles (id_rol)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_rp_permiso FOREIGN KEY (id_permiso) REFERENCES permisos (id_permiso)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS usuarios (
  id_usuario INT NOT NULL AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(255) NOT NULL,
  nombre VARCHAR(100) DEFAULT NULL,
  correo VARCHAR(100) DEFAULT NULL,
  telefono VARCHAR(20) DEFAULT NULL,
  id_rol INT NOT NULL,
  estado VARCHAR(255) NOT NULL,
  requiere_cambio_password TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (id_usuario),
  UNIQUE KEY uk_usuarios_username (username),
  UNIQUE KEY uk_usuarios_correo (correo),
  KEY fk_usuario_rol (id_rol),
  CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES roles (id_rol)
    ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recuperacion_password (
  id INT NOT NULL AUTO_INCREMENT,
  codigo_temporal VARCHAR(10) NOT NULL,
  fecha_expiracion DATETIME(6) NOT NULL,
  usado BIT(1) NOT NULL,
  usuario_id INT NOT NULL,
  PRIMARY KEY (id),
  KEY fk_recuperacion_usuario (usuario_id),
  CONSTRAINT fk_recuperacion_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tipos (
  id_tipo INT NOT NULL AUTO_INCREMENT,
  nombre_tipo VARCHAR(50) NOT NULL,
  PRIMARY KEY (id_tipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS productos (
  id_producto INT NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  cantidad INT DEFAULT 0,
  id_tipo INT DEFAULT NULL,
  precio DOUBLE DEFAULT NULL,
  PRIMARY KEY (id_producto),
  KEY idx_productos_tipo (id_tipo),
  CONSTRAINT fk_productos_tipo FOREIGN KEY (id_tipo) REFERENCES tipos (id_tipo)
    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ventas (
  id INT NOT NULL AUTO_INCREMENT,
  fecha_registro DATETIME(6) NOT NULL,
  total DOUBLE NOT NULL,
  usuario_id INT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_ventas_usuario (usuario_id),
  CONSTRAINT fk_ventas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS venta_detalle (
  id INT NOT NULL AUTO_INCREMENT,
  cantidad INT NOT NULL,
  precio DOUBLE NOT NULL,
  id_producto INT NOT NULL,
  venta_id INT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_detalle_producto (id_producto),
  KEY idx_detalle_venta (venta_id),
  CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto) REFERENCES productos (id_producto),
  CONSTRAINT fk_detalle_venta FOREIGN KEY (venta_id) REFERENCES ventas (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
