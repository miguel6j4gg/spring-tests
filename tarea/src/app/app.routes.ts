import { Routes } from '@angular/router';
import { Inicio } from './inicio/inicio';
import { Productos } from './productos/productos';
import { NoEncontrado } from './no-encontrado/no-encontrado';

export const routes: Routes = [
  { path: '', component: Inicio, title: 'Ford' },
  { path: 'inicio', component: Inicio, title: 'Ford - Inicio' },
  { path: 'productos', component: Productos, title: 'Ford - Productos' },
  { path: '**', component: NoEncontrado, title: 'Ford - No Encontrado' },
];
