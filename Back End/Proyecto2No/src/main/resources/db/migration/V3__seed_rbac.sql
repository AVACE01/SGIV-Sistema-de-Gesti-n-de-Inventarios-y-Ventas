-- V3: seed RBAC base (roles, permisos y asignaciones), idempotente.
-- Rol 1 (Administrador): acceso completo (permisos 1..10).
-- Rol 2 (Supervisor): Productos, Tipos y Ventas (1..6, 8..10).
-- Rol 3 (Empleado): solo Ventas (permiso 8).

INSERT IGNORE INTO roles (id_rol, nombre) VALUES
  (1, 'Administrador'),
  (2, 'Supervisor'),
  (3, 'Empleado');

INSERT IGNORE INTO permisos (id_permiso, nombre_clave, descripcion) VALUES
  (1, 'productos:crear', 'Crear productos'),
  (2, 'productos:editar', 'Editar productos'),
  (3, 'productos:eliminar', 'Eliminar productos'),
  (4, 'tipos:crear', 'Crear tipos de producto'),
  (5, 'tipos:editar', 'Editar tipos de producto'),
  (6, 'tipos:eliminar', 'Eliminar tipos de producto'),
  (7, 'usuarios:gestionar', 'Gestionar usuarios'),
  (8, 'ventas:ver', 'Permite el acceso y visualización del módulo de ventas'),
  (9, 'productos:ver', 'Permite el acceso y visualización del módulo de productos'),
  (10, 'tipos:ver', 'Permite el acceso y visualización del módulo de tipos de producto');

INSERT IGNORE INTO roles_permisos (id_rol, id_permiso) VALUES
  (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10);

INSERT IGNORE INTO roles_permisos (id_rol, id_permiso) VALUES
  (2, 1), (2, 2), (2, 3), (2, 4), (2, 5), (2, 6), (2, 8), (2, 9), (2, 10);

DELETE FROM roles_permisos WHERE id_rol = 3 AND id_permiso <> 8;
INSERT IGNORE INTO roles_permisos (id_rol, id_permiso) VALUES (3, 8);
