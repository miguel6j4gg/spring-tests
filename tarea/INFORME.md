# Informe de Proyecto: Aplicación Angular (Ford)

**Asignatura:** Desarrollo Web / Frontend  
**Rubro del Negocio:** Venta de Vehículos de la marca **Ford**  
**Proyecto:** `tarea/`

---

## 1. Vistas y Enrutamiento (Navegación por URL)

El profesor solicitó que el acceso a cada vista se realice directamente ingresando la URL en la barra de búsqueda del navegador (sin botones de navegación):

| Vista | URL en el navegador | Componente | Descripción |
| :--- | :--- | :--- | :--- |
| **Inicio** | `http://localhost:4200/` (o `/inicio`) | `Inicio` | Vista de bienvenida al concesionario Ford. |
| **Productos** | `http://localhost:4200/productos` | `Productos` | Muestra la tabla con el listado de vehículos Ford. |
| **No Encontrado** | `http://localhost:4200/ruta-inexistente` | `NoEncontrado` | Vista de error 404 que se activa ante cualquier URL que no existe en el sistema. |

### Configuración en `app.routes.ts`:
```typescript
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
```

---

## 2. Identidad Visual e Icono Web

1. **Favicon de la Pestaña:** Se configuró el archivo `ford-logo-flat.svg` dentro de `src/index.html` para que la pestaña del navegador muestre el logo oficial de Ford en lugar del icono predeterminado de Angular:
   ```html
   <link rel="icon" type="image/svg+xml" href="ford-logo-flat.svg">
   ```
2. **Encabezado Común:** En `app.html` se incluye la barra superior con el logo de Ford y debajo el contenedor `<router-outlet>` donde se proyecta la vista según la URL.

---

## 3. ¿Cómo se construye la tabla a partir de datos JSON en Angular?

Para responder y entender cómo se genera la tabla:

### A. Definición de los datos en TypeScript (`productos.ts`)
En JavaScript/TypeScript, un JSON se modela como un **arreglo de objetos**. Cada objeto contiene los campos de un vehículo (`id`, `modelo`, `tipo`, `anio`, `precio`, `stock`, `estado`):

```typescript
export interface Auto {
  id: number;
  modelo: string;
  tipo: string;
  anio: number;
  precio: number;
  stock: number;
  estado: string;
}

export class Productos {
  productos: Auto[] = [
    { id: 1, modelo: 'Ford Mustang GT', tipo: 'Deportivo', anio: 2024, precio: 55000, stock: 3, estado: 'Disponible' },
    { id: 2, modelo: 'Ford Ranger XLT', tipo: 'Pick-up', anio: 2024, precio: 38500, stock: 8, estado: 'Disponible' },
    { id: 3, modelo: 'Ford Explorer', tipo: 'SUV', anio: 2023, precio: 52000, stock: 5, estado: 'Disponible' },
    { id: 4, modelo: 'Ford F-150 Lariat', tipo: 'Pick-up', anio: 2024, precio: 68000, stock: 2, estado: 'Disponible' },
    { id: 5, modelo: 'Ford Bronco Wildtrak', tipo: 'Todo Terreno', anio: 2024, precio: 49000, stock: 4, estado: 'Disponible' },
    { id: 6, modelo: 'Ford Territory', tipo: 'SUV', anio: 2023, precio: 32000, stock: 0, estado: 'Agotado' }
  ];
}
```

### B. Mapeo en la Plantilla HTML (`productos.html`)
La tabla recorre el arreglo con la directiva `@for`:

```html
<table class="tabla-productos">
  <thead>
    <tr>
      <th>ID</th>
      <th>Modelo</th>
      <th>Tipo</th>
      <th>Año</th>
      <th>Precio</th>
      <th>Stock</th>
      <th>Estado</th>
    </tr>
  </thead>
  <tbody>
    @for (auto of productos; track auto.id) {
      <tr>
        <td>{{ auto.id }}</td>
        <td>{{ auto.modelo }}</td>
        <td>{{ auto.tipo }}</td>
        <td>{{ auto.anio }}</td>
        <td>${{ auto.precio }}</td>
        <td>{{ auto.stock }}</td>
        <td>{{ auto.estado }}</td>
      </tr>
    }
  </tbody>
</table>
```

* **`@for (auto of productos; track auto.id)`**: Crea una fila `<tr>` por cada auto en la lista.
* **`{{ auto.propiedad }}` (Interpolación):** Inserta el valor correspondiente dentro de cada celda `<td>` como texto simple, sin componentes ni estilos artificiales.

---

## 4. Guía de Ejecución

1. Abrir la terminal y situarse en la carpeta `tarea`:
   ```bash
   cd /Users/bolsadepapas/Desktop/spring-tests/tarea
   ```
2. Iniciar el servidor:
   ```bash
   ng serve
   ```
3. Probar en el navegador accediendo por URL:
   - `http://localhost:4200/`
   - `http://localhost:4200/productos`
   - `http://localhost:4200/cualquier-otra-cosa`
