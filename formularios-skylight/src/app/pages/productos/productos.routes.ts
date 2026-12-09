import { Routes } from '@angular/router';

export const PRODUCTOS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./list/producto-list').then((m) => m.ProductoList)
  },
  {
    path: 'registrar',
    loadComponent: () =>
      import('./form/producto-form').then((m) => m.ProductoForm)
  },
  {
    path: 'editar/:id',
    loadComponent: () =>
      import('./form/producto-form').then((m) => m.ProductoForm)
  }
];
