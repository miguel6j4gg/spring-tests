import { Component } from '@angular/core';

export interface Auto {
  id: number;
  modelo: string;
  tipo: string;
  anio: number;
  precio: number;
  stock: number;
  estado: string;
}

@Component({
  selector: 'app-productos',
  imports: [],
  templateUrl: './productos.html',
  styleUrl: './productos.css',
})
export class Productos {
  productos: Auto[] = [
    { id: 2, modelo: 'Ford Ranger XLT', tipo: 'Pick-up', anio: 2024, precio: 38500, stock: 8, estado: 'Disponible' },
    { id: 1, modelo: 'Ford Mustang Match One', tipo: 'Deportivo', anio: 2024, precio: 55000, stock: 3, estado: 'Disponible' },
    { id: 3, modelo: 'Ford Explorer', tipo: 'SUV', anio: 2023, precio: 52000, stock: 5, estado: 'Disponible' },
    { id: 4, modelo: 'Ford F-150 Lariat', tipo: 'Pick-up', anio: 2024, precio: 68000, stock: 2, estado: 'Disponible' },
    { id: 5, modelo: 'Ford Bronco Wildtrak', tipo: 'Todo Terreno', anio: 2024, precio: 49000, stock: 4, estado: 'Disponible' },
    { id: 6, modelo: 'Ford Territory', tipo: 'SUV', anio: 2023, precio: 32000, stock: 0, estado: 'Agotado' }
  ];
}

