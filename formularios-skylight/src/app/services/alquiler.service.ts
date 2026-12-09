import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  API_BASE_URL,
  AlquilerResponse,
  RequestActualizarAlquiler,
  RequestAlquiler,
  RequestCancelarAlquiler,
  RequestDevolucionAlquiler,
  ResponseLiquidacionAlquiler
} from '../models/skylight.models';

@Injectable({
  providedIn: 'root'
})
export class AlquilerService {
  private http = inject(HttpClient);
  private apiUrl = `${API_BASE_URL}/alquileres`;

  listar(): Observable<AlquilerResponse[]> {
    return this.http.get<AlquilerResponse[]>(this.apiUrl);
  }

  obtenerPorId(id: number): Observable<AlquilerResponse> {
    return this.http.get<AlquilerResponse>(`${this.apiUrl}/${id}`);
  }

  buscarPorModelo(modelo: string): Observable<AlquilerResponse[]> {
    return this.http.get<AlquilerResponse[]>(
      `${this.apiUrl}/por-modelo?modelo=${encodeURIComponent(modelo)}`
    );
  }

  registrar(request: RequestAlquiler): Observable<AlquilerResponse> {
    return this.http.post<AlquilerResponse>(this.apiUrl, request);
  }

  actualizar(id: number, request: RequestActualizarAlquiler): Observable<AlquilerResponse> {
    return this.http.patch<AlquilerResponse>(`${this.apiUrl}/${id}`, request);
  }

  cancelar(id: number, request: RequestCancelarAlquiler): Observable<AlquilerResponse> {
    return this.http.post<AlquilerResponse>(`${this.apiUrl}/${id}/cancelar`, request);
  }

  procesarDevolucion(
    id: number,
    request: RequestDevolucionAlquiler
  ): Observable<ResponseLiquidacionAlquiler> {
    return this.http.post<ResponseLiquidacionAlquiler>(
      `${this.apiUrl}/${id}/devolucion`,
      request
    );
  }
}
