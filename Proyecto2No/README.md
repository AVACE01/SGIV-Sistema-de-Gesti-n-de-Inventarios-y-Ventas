# Proyecto2No — Frontend SGIV (Angular 21)

SPA standalone del SGIV (Sistema de Gestión de Inventario y Ventas). Consume la API REST Spring Boot del proyecto en `../Back End/Proyecto2No` y usa Bootstrap 5 y Bootstrap Icons.

## Requisitos

- Node.js 22 (`^20.19`, `^22.12` o `>=24`) y npm
- Backend en ejecución en `http://localhost:8080/Proyecto2No` para el uso normal y los E2E

## Inicio rápido

```bash
npm ci
npm start
```

Abre `http://localhost:4200`. La URL de la API se define en:

- `src/environments/environment.ts` (desarrollo): `http://localhost:8080/Proyecto2No`
- `src/environments/environment.prod.ts` (producción): ajustar antes de desplegar

## Scripts

| Script | Descripción |
|---|---|
| `npm start` | Servidor de desarrollo en `http://localhost:4200` |
| `npm run build` | Build de producción con presupuestos de bundle y sin source maps |
| `npm run lint` | ESLint + angular-eslint (TS, HTML y accesibilidad de plantillas) |
| `npm run format` / `format:check` | Aplicar / comprobar Prettier en `src` |
| `npm test` | Tests unitarios con Vitest (modo watch) |
| `npm run test:coverage` | Tests con cobertura y umbrales mínimos |
| `npm run e2e` | Tests E2E con Playwright |
| `npm run e2e:ui` | Playwright en modo UI |

## Arquitectura del frontend

- Componentes **standalone**, rutas con `loadComponent` (lazy loading) en `src/app/app.routes.ts`.
- Layouts: `AuthLayoutComponent` para `/login` y `AdminLayoutComponent` (navbar, footer, skip link) para rutas privadas.
- Guards: `authGuard` (sesión) y guards por permiso/recurso: `productosGuard`, `tiposGuard`, `adminGuard`.
- Servicios `providedIn: 'root'` con `environment.apiBaseUrl`.
- Estado de sesión en `sessionStorage` bajo una clave única `auth_session` (`{ ...usuario, token }`, sin contraseña); helpers en `Service/auth.service.ts`.
- Interceptores en `src/app/interceptors/`:
  - `authInterceptor`: añade `Authorization: Bearer <token>` a las peticiones al backend y cierra sesión/redirige a `/login` ante `401`.
  - `errorInterceptor`: añade `mensajeUsuario` al error y muestra alerta global en fallos de red, `429` y `5xx`; los componentes usan `mensajeDeError` para mensajes homogéneos.
- Formularios con `FormsModule`/`ngModel`; estados de carga/error y mensajes accesibles (`aria-live`, `role="alert"`, labels asociados, foco visible).

## Rutas

| Ruta | Componente | Protección |
|---|---|---|
| `/login` | Login / recuperación | Pública |
| `/listar`, `/add`, `/edit` | Productos | `authGuard` + `productosGuard` |
| `/tipos/listar`, `/tipos/add`, `/tipos/edit` | Tipos | `authGuard` + `tiposGuard` |
| `/ventas` | Ventas | `authGuard` |
| `/admin/gestion-usuarios` | Gestión de usuarios | `authGuard` + `adminGuard` |
| `/admin/permisos` | Matriz de permisos | `authGuard` + `adminGuard` |

## Tests y cobertura

```bash
npm run test:coverage
```

- Runner: **Vitest 4** con `@vitest/coverage-v8` en `jsdom`.
- **25 archivos de test, 64 tests**.
- Umbrales en `angular.json`: **70 % statements, 70 % branches, 60 % functions, 68 % lines** sobre `src/**/*.ts` (excluyendo `main.ts`, specs, `environments`, `app.config.ts`, `app.routes.ts` y `modelo`).
- Build de producción: `sourceMap: false`; presupuestos iniciales 600 kB (warning) / 1 MB (error) y estilos por componente 6 kB / 10 kB.

## E2E (Playwright)

Requiere backend arrancado con MySQL y un administrador disponible (en `dev`, bootstrap `admin` / `Admin123!` en base vacía).

```bash
npx playwright install --with-deps chromium
npm run e2e
```

Variables opcionales:

| Variable | Default | Uso |
|---|---|---|
| `E2E_BASE_URL` | `http://localhost:4200` | URL del frontend |
| `E2E_API_URL` | `http://localhost:8080/Proyecto2No` | URL de la API |
| `E2E_ADMIN_USER` / `E2E_ADMIN_PASSWORD` | `admin` / `Admin123!` | Credenciales de administrador |
| `E2E_NO_SERVER` | — | No levantar el servidor Angular automáticamente |
| `E2E_RECOVERY_CODE` | — | Código real opcional para completar el flujo de recuperación |

Specs en `e2e/`: autenticación, CRUD de productos/tipos, ventas, gestión de usuarios y recuperación de contraseña (8 tests en 5 archivos). El `webServer` de Playwright ejecuta `npm start -- --port 4200` salvo `E2E_NO_SERVER`.

## Documentación relacionada

- README raíz en el directorio superior.
- Documentación local de arquitectura y ADR-0012 en `.agents/Contexto del proyecto/`.
