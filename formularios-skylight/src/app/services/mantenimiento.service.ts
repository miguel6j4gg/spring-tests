import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  API_BASE_URL,
  MantenimientoResponse,
  RequestMantenimiento
} from '../models/skylight.models';

@Injectable({
  providedIn: 'root'
})
export class MantenimientoService {
  private http = inject(HttpClient);
  private apiUrl = `${API_BASE_URL}/mantenimientos`;

  listar(): Observable<MantenimientoResponse[]> {
    return this.http.get<MantenimientoResponse[]>(this.apiUrl);
  }

  obtenerPorId(id: number): Observable<MantenimientoResponse> {
    return this.http.get<MantenimientoResponse>(`${this.apiUrl}/${id}`);
  }

  registrar(request: RequestMantenimiento): Observable<MantenimientoResponse> {
    return this.http.post<MantenimientoResponse>(this.apiUrl, request);
  }

  actualizarFechaRealizado(id: number, fechaRealizado: string): Observable<MantenimientoResponse> {
    return this.http.patch<MantenimientoResponse>(`${this.apiUrl}/${id}`, { fechaRealizado });
  }
}
