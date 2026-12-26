import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { AUTH_TOKEN_KEY, AUTH_USER_KEY } from '../Service/auth.service';

/**
 * Adjunta el JWT (Authorization: Bearer) a las peticiones dirigidas al backend
 * y cierra la sesión redirigiendo a /login ante un 401 (ADR-0008).
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const esApi = req.url.startsWith(environment.apiBaseUrl);
  const token = sessionStorage.getItem(AUTH_TOKEN_KEY);

  const peticion =
    esApi && token && !req.headers.has('Authorization')
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(peticion).pipe(
    catchError((error: HttpErrorResponse) => {
      const esLogin = req.url.endsWith('/auth/login');
      if (esApi && error.status === 401 && !esLogin) {
        sessionStorage.removeItem(AUTH_TOKEN_KEY);
        sessionStorage.removeItem(AUTH_USER_KEY);
        router.navigate(['/login']);
      }
      return throwError(() => error);
    }),
  );
};
