import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../Service/auth.service';

export const productosGuard: CanActivateFn = (_route, _state) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.isAutenticado() && authService.puedeVerProductos()) {
    return true;
  }

  // Si no tiene permiso de ver productos (ej. Empleado), redirigir a ventas
  router.navigate(['/ventas']);
  return false;
};
