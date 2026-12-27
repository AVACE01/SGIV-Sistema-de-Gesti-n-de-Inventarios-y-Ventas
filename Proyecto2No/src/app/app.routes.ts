import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';
import { adminGuard } from './guards/admin.guard';
import { productosGuard } from './guards/productos.guard';
import { tiposGuard } from './guards/tipos.guard';

export const routes: Routes = [
  // 1. Redirección automática de la raíz a login
  { path: '', redirectTo: 'login', pathMatch: 'full' },

  // 2. Rutas Públicas (Sin Header/Navbar administrativo) - carga diferida
  {
    path: '',
    loadComponent: () =>
      import('./layouts/auth-layout/auth-layout.component').then((m) => m.AuthLayoutComponent),
    children: [
      {
        path: 'login',
        loadComponent: () => import('./login/login').then((m) => m.LoginComponent),
      },
    ],
  },

  // 3. Rutas Privadas / Protegidas (Con Navbar, Footer y autenticación)
  {
    path: '',
    loadComponent: () =>
      import('./layouts/admin-layout/admin-layout.component').then((m) => m.AdminLayoutComponent),
    canActivate: [authGuard],
    children: [
      {
        path: 'listar',
        loadComponent: () => import('./productos/listar/listar').then((m) => m.Listar),
        canActivate: [productosGuard],
      },
      {
        path: 'add',
        loadComponent: () => import('./productos/add/add').then((m) => m.Add),
        canActivate: [productosGuard],
      },
      {
        path: 'edit',
        loadComponent: () => import('./productos/edit/edit').then((m) => m.Edit),
        canActivate: [productosGuard],
      },
      {
        path: 'tipos/listar',
        loadComponent: () => import('./tipos/listar/listar').then((m) => m.Listartipos),
        canActivate: [tiposGuard],
      },
      {
        path: 'tipos/add',
        loadComponent: () => import('./tipos/add/add').then((m) => m.AddTipos),
        canActivate: [tiposGuard],
      },
      {
        path: 'tipos/edit',
        loadComponent: () => import('./tipos/edit/edit').then((m) => m.EditTipos),
        canActivate: [tiposGuard],
      },
      {
        path: 'ventas',
        loadComponent: () => import('./ventas/ventas.component').then((m) => m.VentasComponent),
      },
      {
        path: 'admin/gestion-usuarios',
        loadComponent: () =>
          import('./admin/gestion-usuarios/gestion-usuarios.component').then(
            (m) => m.GestionUsuariosComponent,
          ),
        canActivate: [adminGuard],
      },
      {
        path: 'admin/permisos',
        loadComponent: () =>
          import('./admin/matriz-permisos/matriz-permisos.component').then(
            (m) => m.MatrizPermisosComponent,
          ),
        canActivate: [adminGuard],
      },
    ],
  },

  // 4. Comodín
  { path: '**', redirectTo: 'login' },
];
