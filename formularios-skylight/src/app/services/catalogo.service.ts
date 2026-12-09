import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, forkJoin, map } from 'rxjs';
import {
  API_BASE_URL,
  Cliente,
  Empleado,
  Empresa,
  EntidadOpcion,
  Producto
} from '../models/skylight.models';

@Injectable({
  providedIn: 'root'
})
export class CatalogoService {
  private http = inject(HttpClient);

  listarClientes(): Observable<Cliente[]> {
    return this.http.get<Cliente[]>(`${API_BASE_URL}/clientes`);
  }

  listarEmpresas(): Observable<Empresa[]> {
    return this.http.get<Empresa[]>(`${API_BASE_URL}/empresas`);
  }

  listarProductos(): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${API_BASE_URL}/productos`);
  }

  listarAccesoriosAlquiler(): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${API_BASE_URL}/productos/tipo/ACCESORIO`);
  }

  listarProductosMantenimiento(): Observable<Producto[]> {
    return this.http.get<Producto[]>(`${API_BASE_URL}/productos/tipo/MANTENIMIENTO`);
  }

  listarEmpleados(): Observable<Empleado[]> {
    return this.http.get<Empleado[]>(`${API_BASE_URL}/empleados`);
  }

  listarEntidadesDisponibles(): Observable<EntidadOpcion[]> {
    return forkJoin({
      clientes: this.listarClientes(),
      empresas: this.listarEmpresas()
    }).pipe(
      map(({ clientes, empresas }) => {
        const opcionesEmpresas: EntidadOpcion[] = empresas
          .filter((e) => e.entidadId > 0)
          .map((e) => ({
            entidadId: e.entidadId,
            etiqueta: `${e.razonSocial} (RUC: ${e.ruc})`,
            documento: e.ruc,
            nombre: e.razonSocial,
            correo: e.correo ?? '—',
            telefono: e.telefono ?? '—',
            tipo: 'Empresa'
          }));

        const opcionesClientes: EntidadOpcion[] = clientes
          .filter((c) => c.entidadId > 0)
          .map((c) => {
            const nombreCompleto =
              c.apellido && c.apellido.toLowerCase() !== 'empresa'
                ? `${c.nombre} ${c.apellido}`
                : c.nombre;
            return {
              entidadId: c.entidadId,
              etiqueta: `${nombreCompleto} (Doc: ${c.documento})`,
              documento: c.documento,
              nombre: nombreCompleto,
              correo: c.email ?? '—',
              telefono: c.telefono ?? '—',
              tipo: 'Cliente'
            };
          });

        return [...opcionesEmpresas, ...opcionesClientes];
      })
    );
  }
}
