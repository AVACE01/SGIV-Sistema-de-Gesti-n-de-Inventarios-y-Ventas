import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../Service/auth.service';

export const tiposGuard: CanActivateFn = (_route, _state) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.isAutenticado() && authService.puedeVerTipos()) {
    return true;
  }

  // Si no tiene permiso de ver tipos (ej. Empleado), redirigir a ventas
  router.navigate(['/ventas']);
  return false;
};
