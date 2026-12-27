import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { Alert } from '../Service/alert';

/** Mensaje legible y uniforme para cualquier error HTTP del backend. */
export function mensajeDeError(error: unknown, fallback = 'Ocurrió un error inesperado.'): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }
  const mensajeBackend =
    typeof error.error?.mensaje === 'string' && error.error.mensaje.trim()
      ? error.error.mensaje.trim()
      : null;

  if (error.status === 0) {
    return 'No se pudo conectar con el servidor. Verifica tu conexión.';
  }
  if (mensajeBackend) {
    return mensajeBackend;
  }
  switch (error.status) {
    case 400:
      return 'La solicitud contiene datos inválidos.';
    case 401:
      return 'Tu sesión no es válida o ha expirado. Inicia sesión nuevamente.';
    case 403:
      return 'No tienes permisos para realizar esta acción.';
    case 404:
      return 'El recurso solicitado no existe.';
    case 429:
      return 'Demasiadas solicitudes. Espera un momento e intenta de nuevo.';
    default:
      return error.status >= 500
        ? 'Error interno del servidor. Intenta nuevamente más tarde.'
        : fallback;
  }
}

/**
 * Interceptor global de errores: normaliza el error HTTP agregando
 * `mensajeUsuario` y muestra una alerta global para fallos de red/servidor
 * (los errores de negocio 4xx los muestran los componentes en su contexto).
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const alertService = inject(Alert);
  const esApi = req.url.startsWith(environment.apiBaseUrl);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const mensaje = mensajeDeError(error);
      const errorNormalizado =
        error instanceof HttpErrorResponse
          ? Object.assign(error, { mensajeUsuario: mensaje })
          : error;

      const esErrorGlobal =
        esApi && (error.status === 0 || error.status === 429 || error.status >= 500);
      if (esErrorGlobal) {
        alertService.error(mensaje);
      }
      return throwError(() => errorNormalizado);
    }),
  );
};
