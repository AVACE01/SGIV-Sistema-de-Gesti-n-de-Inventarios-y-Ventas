# Proyecto2No — Backend SGIV (Spring Boot 3.2.5)

API REST del SGIV (Sistema de Gestión de Inventario y Ventas). Java 17, Spring Boot 3.2.5, Spring Security con JWT HS256, Spring Data JPA/Hibernate, Flyway y MySQL 8.

## Requisitos

- Java 17 (JDK)
- MySQL 8 en `localhost:3306` (o `DB_URL` personalizada)
- Docker opcional para los tests de integración con Testcontainers

## Configuración

Las credenciales no se versionan. Crea `application-local.properties` a partir del ejemplo o define variables de entorno:

```powershell
Copy-Item application-local.properties.example application-local.properties
```

```properties
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:root}
```

Perfiles:

- `dev` (por defecto): `application-dev.properties`; `allow-legacy-plaintext-passwords=true` solo para migración local; logging DEBUG del paquete; bootstrap de administrador si la base está vacía.
- `prod`: `application-prod.properties`; `ddl-auto=validate`, `allow-legacy-plaintext-passwords=false`, logging INFO, sin bootstrap de administrador.

Variables relevantes: `DB_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (obligatorio en prod), `JWT_EXPIRATION_MS`, `CORS_ALLOWED_ORIGINS`, `RATE_LIMIT_*`, `PASSWORD_*`, `RECOVERY_CODE_*`, `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_PASSWORD`, `FLYWAY_ENABLED`. Ver `src/main/resources/application.properties` y el README raíz.

## Base de datos y migraciones

Flyway (`spring.flyway.locations=classpath:db/migration`) aplica:

- `V1__esquema_inicial.sql`: esquema base (`roles`, `permisos`, `roles_permisos`, `usuarios`, `tipos`, `productos`, `ventas`, `ventas_detalle`, `recuperacion_password`).
- `V2__recuperacion_password_columnas.sql`: añade de forma idempotente `codigo_hash` e `intentos` a `recuperacion_password`.
- `V3__seed_rbac.sql`: roles (Administrador, Supervisor, Empleado), permisos y asignaciones RBAC.

`ddl-auto=validate` y `open-in-view=false` están fijados en la configuración común. En una base limpia en `dev` se crea el administrador inicial con `BOOTSTRAP_ADMIN_USERNAME`/`BOOTSTRAP_ADMIN_PASSWORD` y `requiereCambioPassword=true`.

## Arranque

```powershell
.\mvnw.cmd spring-boot:run
```

```bash
./mvnw spring-boot:run
```

- API: `http://localhost:8080/Proyecto2No`
- Endpoints agrupados: `/auth`, `/productos`, `/tipos`, `/usuarios`, `/ventas`.

## Tests

```powershell
.\mvnw.cmd test
```

- **52 tests** en total: 46 unitarios/controladores y 6 de integración con Testcontainers/MySQL (`AuthIntegrationTest` y `RbacVentasIntegrationTest`), omitidos si no hay Docker (`disabledWithoutDocker=true`) y ejecutados en CI Ubuntu.
- Cobertura funcional: seguridad de controladores, `PermisoInterceptor`, DTOs, repositorios, `PasswordPolicy`, `UsuarioServiceImpl`, login/registro con Flyway y RBAC real sobre ventas.

## Seguridad

- JWT HS256 (`JwtService`, `JwtAuthenticationFilter`), contraseñas BCrypt, `RateLimitFilter`, bloqueo temporal por intentos fallidos (`LoginAttemptService`).
- CORS global por `app.cors.allowed-origins`; manejo de errores uniforme con `GlobalExceptionHandler`.
- Política de contraseñas configurable (`PasswordPolicy`) aplicada en registro, cambio por datos de contacto, recuperación y restablecimiento administrativo.
- Códigos de recuperación hasheados en `codigo_hash`, con expiración (15 min por defecto) y máximo de intentos (5 por defecto). `EmailService`/`WhatsAppService` solo simulan el envío registrando el código en `dev` con `[SOLO DEV]`; en `prod` no se registra.
