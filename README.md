# SGIV — Sistema de Gestión de Inventario y Ventas

Aplicación cliente-servidor de alcance académico/local compuesta por una SPA en **Angular 21** y una API REST en **Spring Boot 3.2.5 + MySQL 8**, con autenticación JWT, autorización RBAC (Rol–Permiso), gestión de productos, tipos, ventas y usuarios.

> Estado: alcance P0, P1 y P2 completado y verificado localmente/CI. El despliegue productivo, HTTPS, Docker/Nginx, monitoreo y proveedores reales de correo/WhatsApp quedan fuera de este alcance (ver ADR-0012 en `.agents/Contexto del proyecto/ADRs/`).

## Stack

| Capa | Tecnología |
|---|---|
| Frontend | Angular 21.2.x (standalone, signals, lazy loading), Bootstrap 5.3, RxJS, Vitest 4 + v8 coverage, Playwright, ESLint/angular-eslint, Prettier |
| Backend | Java 17, Spring Boot 3.2.5, Spring Web/Security/Data JPA, Hibernate, Flyway, JWT HS256 (jjwt), Bean Validation, Testcontainers |
| Base de datos | MySQL 8 (`examenproducto`) |
| CI | GitHub Actions (Maven + Testcontainers, lint/format/tests/coverage/build/audit, E2E con MySQL) y Dependabot |

## Estructura del repositorio

```text
.
├── Back End/Proyecto2No/    # API REST Spring Boot (Maven Wrapper)
├── Proyecto2No/             # SPA Angular 21
├── .github/                 # Workflow CI y configuración Dependabot
└── README.md
```

La documentación de arquitectura y decisiones vive en `.agents/Contexto del proyecto/` (carpeta local de análisis; no forma parte del artefacto desplegable), incluyendo `Tecnologias y Arquitectura.md` y los ADRs en `ADRs/`.

## Requisitos

- **Java 17** (JDK)
- **Node.js 22** (Angular 21 admite `^20.19`, `^22.12` o `>=24`) y npm
- **MySQL 8** en `localhost:3306` (o la URL que se configure)
- **Docker** opcional localmente: necesario para ejecutar los tests de integración con Testcontainers y para E2E; no es necesario para arrancar la aplicación con MySQL local
- Navegadores de Playwright solo si se ejecutan los E2E: `npx playwright install --with-deps chromium`

## Puesta en marcha local

### 1. Base de datos

Crea la base (la URL de desarrollo incluye `createDatabaseIfNotExist=true`) o usa una existente. Las credenciales **no** están versionadas: copia el ejemplo y ajústalo, o define variables de entorno.

```powershell
Copy-Item "Back End\Proyecto2No\application-local.properties.example" "Back End\Proyecto2No\application-local.properties"
```

```properties
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:root}
```

Al arrancar, **Flyway** aplica las migraciones `V1`–`V3` (esquema + seed RBAC) de forma idempotente; Hibernate solo valida el mapeo (`ddl-auto=validate`). En una base vacía en perfil `dev`, `DevDataInitializer` crea el administrador inicial con `requiereCambioPassword=true`.

### 2. Backend

```powershell
cd "Back End\Proyecto2No"
.\mvnw.cmd spring-boot:run
```

```bash
cd "Back End/Proyecto2No"
./mvnw spring-boot:run
```

- API: `http://localhost:8080/Proyecto2No`
- Perfil por defecto: `dev` (`application-dev.properties`)
- Administrador bootstrap (solo perfil `dev`, base vacía):
  - usuario: `BOOTSTRAP_ADMIN_USERNAME` (por defecto `admin`)
  - contraseña: `BOOTSTRAP_ADMIN_PASSWORD` (por defecto `Admin123!`)
  - cámbiala en el primer acceso; en `prod` este bootstrap no se ejecuta.

### 3. Frontend

```bash
cd Proyecto2No
npm ci
npm start
```

Abre `http://localhost:4200`. La URL del backend se configura en `Proyecto2No/src/environments/environment.ts` (desarrollo) y `environment.prod.ts` (producción).

## Variables de entorno principales

### Backend

| Variable | Default / perfil | Uso |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | Perfil activo (`dev` o `prod`) |
| `DB_URL` | `jdbc:mysql://localhost:3306/examenproducto?...` | URL JDBC sin credenciales |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` (o `DB_USERNAME` / `DB_PASSWORD` vía `application-local.properties`) | — | Credenciales MySQL |
| `JWT_SECRET` | solo dev tiene default; **obligatorio en prod** | Clave HS256 (mínimo 32 bytes) |
| `JWT_EXPIRATION_MS` | `7200000` (2 h) | Expiración del token |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Orígenes permitidos por CORS |
| `RATE_LIMIT_ENABLED`, `RATE_LIMIT_MAX_REQUESTS`, `RATE_LIMIT_WINDOW_MS` | `true`, `20`, `60000` | Rate limiting |
| `PASSWORD_MIN_LENGTH`, `PASSWORD_REQUIRE_UPPER`, `PASSWORD_REQUIRE_LOWER`, `PASSWORD_REQUIRE_DIGIT` | `8`, `true`, `true`, `true` | Política de contraseñas |
| `RECOVERY_CODE_EXPIRATION_MINUTES`, `RECOVERY_CODE_MAX_ATTEMPTS` | `15`, `5` | Expiración e intentos de códigos de recuperación |
| `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_PASSWORD` | `admin`, `Admin123!` | Administrador inicial solo en `dev` |
| `FLYWAY_ENABLED` | `true` | Activar/desactivar migraciones |

### Frontend

| Variable / archivo | Uso |
|---|---|
| `environment.apiBaseUrl` | URL base de la API (`http://localhost:8080/Proyecto2No` en dev) |
| `E2E_BASE_URL` | URL del frontend para Playwright (default `http://localhost:4200`) |
| `E2E_API_URL` | URL de la API para Playwright (default `http://localhost:8080/Proyecto2No`) |
| `E2E_ADMIN_USER`, `E2E_ADMIN_PASSWORD` | Credenciales del administrador para E2E |
| `E2E_NO_SERVER` | Si está definida, Playwright no levanta el servidor Angular |
| `E2E_RECOVERY_CODE` | Código real opcional para validar el paso 2 de recuperación |

## Tests, calidad y cobertura

### Backend

```powershell
cd "Back End\Proyecto2No"
.\mvnw.cmd test
```

- **52 tests** en total: 46 se ejecutan siempre y 6 son de integración con Testcontainers/MySQL (`@Testcontainers(disabledWithoutDocker = true)`), que se omiten si no hay Docker local y se ejecutan en CI.
- Los tests cubren seguridad de controladores, `PermisoInterceptor`, servicios, `PasswordPolicy`, `UsuarioServiceImpl`, repositorios, login/registro con Flyway y RBAC real de ventas.

### Frontend

```bash
cd Proyecto2No
npm ci
npm run lint           # ESLint + angular-eslint
npm run format:check   # Prettier
npm run test:coverage  # Vitest + cobertura con umbrales
npm run build          # build de producción con presupuestos
npm run e2e            # Playwright (requiere backend + MySQL)
```

- **25 archivos de test, 64 tests** unitarios/componentes.
- Cobertura mínima configurada en `angular.json`: **70 % statements, 70 % branches, 60 % functions, 68 % lines**.
- Build de producción: `sourceMap: false`, presupuestos iniciales (warning 600 kB / error 1 MB) y por componente (warning 6 kB / error 10 kB), rutas con `loadComponent`.
- `npm audit --omit=dev --audit-level=high` es el gate de seguridad de dependencias de producción (0 vulnerabilidades al cierre de P1/P2).

### E2E con Playwright

Con el backend en ejecución (MySQL con datos/seed y administrador disponible):

```bash
cd Proyecto2No
npx playwright install --with-deps chromium
npm run e2e
```

Los 8 tests E2E (5 archivos) cubren login/registro/cierre de sesión, CRUD de producto y tipo, flujo de venta, gestión de usuarios y recuperación de contraseña. Playwright levanta el servidor Angular automáticamente (`npm start -- --port 4200`) salvo que `E2E_NO_SERVER` esté definido.

## Integración continua y dependencias

- `.github/workflows/ci.yml`:
  - **backend**: `./mvnw verify` en Ubuntu con Docker disponible (Testcontainers), publica reportes y el jar.
  - **frontend**: `npm ci`, lint, `format:check`, `test:coverage`, `build`, `npm audit --omit=dev --audit-level=high` y artefacto de cobertura.
  - **dependency-check**: escaneo OWASP informativo del backend con reporte HTML (no bloquea por avisos del NVD).
  - **e2e**: MySQL 8 como servicio, backend en perfil `dev` con admin bootstrap y Playwright Chromium.
- `.github/dependabot.yml`: actualizaciones semanales agrupadas para npm (Angular, testing, tooling), Maven (Spring, Testcontainers, Flyway) y mensuales para GitHub Actions. La estrategia está documentada en el ADR-0012.

## Seguridad y alcance

- Autenticación JWT HS256, contraseñas BCrypt, CORS restringido, rate limiting y bloqueo temporal tras intentos fallidos.
- Política de contraseñas aplicada en registro, cambio por datos de contacto, recuperación y restablecimiento administrativo.
- Códigos de recuperación hasheados, con expiración (15 min) y máximo de intentos (5); en `dev` el envío se simula mediante log con marca `[SOLO DEV]`, en `prod` no se registra.
- Sesión única en frontend con clave `auth_session` en `sessionStorage`; `errorInterceptor` centraliza mensajes de error y estados de carga/error consistentes.
- Sin datos sensibles en logs de producción; `open-in-view=false`; relaciones JPA resueltas en servicios; source maps no públicos en producción.

### Fuera de alcance (pospuesto)

- Despliegue productivo, Docker/compose y Nginx.
- HTTPS/TLS, cabeceras de seguridad y hardening de infraestructura.
- Staging, monitoreo, backups y observabilidad avanzada.
- Proveedor real de correo/WhatsApp para recuperación de contraseña.

## Documentación

Documentación local del proyecto (carpeta `.agents/`, no versionada en el repositorio):

- `.agents/Contexto del proyecto/Tecnologias y Arquitectura.md`
- `.agents/Contexto del proyecto/ADRs/README.md`
- `.agents/Contexto del proyecto/ADRs/0012-calidad-seguridad-ci-p1-p2.md`
