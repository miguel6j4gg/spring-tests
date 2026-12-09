import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  API_BASE_URL,
  MantenimientoResponse,
  RequestCancelarMantenimiento,
  RequestEjecutarMantenimiento,
  RequestMantenimiento,
  RequestReprogramarMantenimiento,
  ResponseProductoConsumido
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

  ejecutar(id: number, request: RequestEjecutarMantenimiento): Observable<MantenimientoResponse> {
    return this.http.post<MantenimientoResponse>(`${this.apiUrl}/${id}/ejecutar`, request);
  }

  reprogramar(
    id: number,
    request: RequestReprogramarMantenimiento
  ): Observable<MantenimientoResponse> {
    return this.http.patch<MantenimientoResponse>(`${this.apiUrl}/${id}/reprogramar`, request);
  }

  cancelar(id: number, request: RequestCancelarMantenimiento): Observable<MantenimientoResponse> {
    return this.http.post<MantenimientoResponse>(`${this.apiUrl}/${id}/cancelar`, request);
  }

  actualizarFechaRealizado(id: number, fechaRealizado: string): Observable<MantenimientoResponse> {
    return this.http.patch<MantenimientoResponse>(`${this.apiUrl}/${id}`, { fechaRealizado });
  }

  buscarPorTecnicoYTipo(dni: string, tipo: string): Observable<MantenimientoResponse[]> {
    return this.http.get<MantenimientoResponse[]>(
      `${this.apiUrl}/por-tecnico?dni=${encodeURIComponent(dni)}&tipo=${encodeURIComponent(tipo)}`
    );
  }

  resumenProductosPorEquipo(codigoEquipo: string): Observable<ResponseProductoConsumido[]> {
    return this.http.get<ResponseProductoConsumido[]>(
      `${this.apiUrl}/resumen-productos/${encodeURIComponent(codigoEquipo)}`
    );
  }
}
