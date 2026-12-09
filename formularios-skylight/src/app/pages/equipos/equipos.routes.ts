import { Routes } from '@angular/router';

export const EQUIPOS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./list/equipo-list').then((m) => m.EquipoList)
  },
  {
    path: 'registrar',
    loadComponent: () =>
      import('./form/equipo-form').then((m) => m.EquipoForm)
  },
  {
    path: 'editar/:id',
    loadComponent: () =>
      import('./form/equipo-form').then((m) => m.EquipoForm)
  }
];
