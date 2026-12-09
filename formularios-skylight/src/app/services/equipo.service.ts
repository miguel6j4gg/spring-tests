import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL, Equipo, RequestEquipo } from '../models/skylight.models';

@Injectable({
  providedIn: 'root'
})
export class EquipoService {
  private http = inject(HttpClient);
  private apiUrl = `${API_BASE_URL}/equipos`;

  listar(): Observable<Equipo[]> {
    return this.http.get<Equipo[]>(this.apiUrl);
  }

  obtenerPorId(id: number): Observable<Equipo> {
    return this.http.get<Equipo>(`${this.apiUrl}/${id}`);
  }

  buscarPorUbicacion(ubicacion: string): Observable<Equipo[]> {
    return this.http.get<Equipo[]>(`${this.apiUrl}/ubicacion/${encodeURIComponent(ubicacion)}`);
  }

  registrar(request: RequestEquipo): Observable<Equipo> {
    return this.http.post<Equipo>(this.apiUrl, request);
  }

  actualizar(id: number, request: RequestEquipo): Observable<Equipo> {
    return this.http.put<Equipo>(`${this.apiUrl}/${id}`, request);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
