import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';
import { adminGuard } from './guards/admin.guard';
import { productosGuard } from './guards/productos.guard';
import { tiposGuard } from './guards/tipos.guard';

// Layouts
import { AuthLayoutComponent } from './layouts/auth-layout/auth-layout.component';
import { AdminLayoutComponent } from './layouts/admin-layout/admin-layout.component';

// Componentes
import { LoginComponent } from './login/login';
import { Listar } from './productos/listar/listar';
import { Add } from './productos/add/add';
import { Edit } from './productos/edit/edit';
import { Listartipos } from './tipos/listar/listar';
import { AddTipos } from './tipos/add/add';
import { EditTipos } from './tipos/edit/edit';
import { GestionUsuariosComponent } from './admin/gestion-usuarios/gestion-usuarios.component';
import { MatrizPermisosComponent } from './admin/matriz-permisos/matriz-permisos.component';
import { VentasComponent } from './ventas/ventas.component';

export const routes: Routes = [
  // 1. Redirección automática de la raíz a login
  { path: '', redirectTo: 'login', pathMatch: 'full' },

  // 2. Rutas Públicas (Sin Header/Navbar administrativo)
  {
    path: '',
    component: AuthLayoutComponent,
    children: [{ path: 'login', component: LoginComponent }],
  },

  // 3. Rutas Privadas / Protegidas (Con Navbar, Footer y autenticación)
  {
    path: '',
    component: AdminLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: 'listar', component: Listar, canActivate: [productosGuard] },
      { path: 'add', component: Add, canActivate: [productosGuard] },
      { path: 'edit', component: Edit, canActivate: [productosGuard] },
      { path: 'tipos/listar', component: Listartipos, canActivate: [tiposGuard] },
      { path: 'tipos/add', component: AddTipos, canActivate: [tiposGuard] },
      { path: 'tipos/edit', component: EditTipos, canActivate: [tiposGuard] },
      { path: 'ventas', component: VentasComponent },
      {
        path: 'admin/gestion-usuarios',
        component: GestionUsuariosComponent,
        canActivate: [adminGuard],
      },
      { path: 'admin/permisos', component: MatrizPermisosComponent, canActivate: [adminGuard] },
    ],
  },

  // 4. Comodín
  { path: '**', redirectTo: 'login' },
];
