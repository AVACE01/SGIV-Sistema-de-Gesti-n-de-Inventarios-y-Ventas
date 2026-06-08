import { Routes } from '@angular/router';
import { Listar } from './productos/listar/listar';
import { Add } from './productos/add/add';
import { Edit } from './productos/edit/edit';
import { Inicio } from './Bienvenidosnidos/inicio/inicio';
import { Listartipos } from './tipos/listar/listar';
import { AddTipos } from './tipos/add/add';
import { EditTipos } from './tipos/edit/edit';

export const routes: Routes = [
  { path: '', component: Inicio },
  { path: 'tipos/listar', component: Listartipos },
  { path: 'tipos/add', component: AddTipos },
  { path: 'tipos/edit', component: EditTipos },
  { path: 'listar', component: Listar },
  { path: 'add', component: Add },
  { path: 'edit', component: Edit },
];
