import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'inicio',
    pathMatch: 'full'
  },
  {
    path: 'inicio',
    loadComponent: () =>
      import('./pages/inicio/inicio').then(m => m.Inicio)
  },
  {
    path: 'equipos',
    loadChildren: () =>
      import('./pages/equipos/equipos.routes').then(m => m.EQUIPOS_ROUTES)
  },
  {
    path: 'productos',
    loadChildren: () =>
      import('./pages/productos/productos.routes').then(m => m.PRODUCTOS_ROUTES)
  },
  {
    path: 'alquiler',
    loadChildren: () =>
      import('./pages/alquiler/alquiler.routes').then(m => m.ALQUILER_ROUTES)
  },
  {
    path: 'devolucion',
    loadComponent: () =>
      import('./pages/devolucion/devolucion').then(m => m.Devolucion)
  },
  {
    path: 'mantenimiento',
    loadChildren: () =>
      import('./pages/mantenimiento/mantenimiento.routes').then(m => m.MANTENIMIENTO_ROUTES)
  },
  {
    path: 'cotizacion',
    loadChildren: () =>
      import('./pages/cotizacion/cotizacion.routes').then(m => m.COTIZACION_ROUTES)
  },
  {
    path: '**',
    redirectTo: 'inicio'
  }
];
