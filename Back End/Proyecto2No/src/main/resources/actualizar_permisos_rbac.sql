-- Script de migración / actualización idempotente de permisos RBAC
-- Objetivo:
-- Rol 1 (Administrador): Acceso completo.
-- Rol 2 (Supervisor): Solo módulos Productos, Tipos y Ventas (visibilidad y gestión operativa).
-- Rol 3 (Empleado): Únicamente módulo Ventas (visibilidad/acceso).

USE examenproducto;

-- 1. Insertar permisos de visibilidad si no existen
INSERT IGNORE INTO permisos (id_permiso, nombre_clave, descripcion) VALUES 
(8, 'ventas:ver', 'Permite el acceso y visualización del módulo de ventas'),
(9, 'productos:ver', 'Permite el acceso y visualización del módulo de productos'),
(10, 'tipos:ver', 'Permite el acceso y visualización del módulo de tipos de producto');

-- 2. Asegurar asignación en Rol 1 (Administrador)
INSERT IGNORE INTO roles_permisos (id_rol, id_permiso) VALUES 
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10);

-- 3. Asegurar asignación en Rol 2 (Supervisor)
-- Productos, Tipos y Ventas
INSERT IGNORE INTO roles_permisos (id_rol, id_permiso) VALUES 
(2, 1), (2, 2), (2, 3), (2, 4), (2, 5), (2, 6), (2, 8), (2, 9), (2, 10);

-- 4. Rol 3 (Empleado): Únicamente ventas:ver
DELETE FROM roles_permisos WHERE id_rol = 3;
INSERT INTO roles_permisos (id_rol, id_permiso) VALUES (3, 8);
