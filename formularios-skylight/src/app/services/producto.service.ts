import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL, Producto, RequestProducto } from '../models/skylight.models';

@Injectable({
  providedIn: 'root'
})
export class ProductoService {
  private http = inject(HttpClient);
  private apiUrl = `${API_BASE_URL}/productos`;

  listar(): Observable<Producto[]> {
    return this.http.get<Producto[]>(this.apiUrl);
  }

  obtenerPorId(id: number): Observable<Producto> {
    return this.http.get<Producto>(`${this.apiUrl}/${id}`);
  }

  buscarPorCategoria(categoria: string): Observable<Producto[]> {
    return this.http.get<Producto[]>(
      `${this.apiUrl}/categoria/${encodeURIComponent(categoria)}`
    );
  }

  buscarPorTipoUso(tipoUso: 'MANTENIMIENTO' | 'ACCESORIO' | string): Observable<Producto[]> {
    return this.http.get<Producto[]>(
      `${this.apiUrl}/tipo/${encodeURIComponent(tipoUso)}`
    );
  }

  registrar(request: RequestProducto): Observable<Producto> {
    return this.http.post<Producto>(this.apiUrl, request);
  }

  actualizar(id: number, request: RequestProducto): Observable<Producto> {
    return this.http.put<Producto>(`${this.apiUrl}/${id}`, request);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
