import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../Service/auth.service';

export const adminGuard: CanActivateFn = (_route, _state) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.isAutenticado() && authService.esAdmin()) {
    return true;
  }

  // Redirigir al inventario si no tiene rol de Administrador
  router.navigate(['/listar']);
  return false;
};
