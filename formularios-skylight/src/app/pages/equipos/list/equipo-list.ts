import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Equipo } from '../../../models/skylight.models';
import { EquipoService } from '../../../services/equipo.service';
import { ModalComponent } from '../../../shared/components/modal/modal.component';

@Component({
  selector: 'app-equipo-list',
  standalone: true,
  imports: [RouterLink, FormsModule, ModalComponent],
  templateUrl: './equipo-list.html',
  styleUrl: './equipo-list.css'
})
export class EquipoList implements OnInit {
  private equipoService = inject(EquipoService);
  private cdr = inject(ChangeDetectorRef);

  registros: Equipo[] = [];
  ubicacionesDisponibles: string[] = [];
  ubicacionFiltro = '';
  idBusqueda: number | null = null;

  cargando = true;
  procesandoEliminacion = false;
  errorServidor = '';
  mensajeExito = '';

  seleccionado: Equipo | null = null;
  porEliminar: Equipo | null = null;

  ngOnInit(): void {
    this.cargarEquipos();
  }

  cargarEquipos(limpiarMensajes = true): void {
    this.cargando = true;
    this.errorServidor = '';
    if (limpiarMensajes) {
      this.mensajeExito = '';
    }
    this.ubicacionFiltro = '';
    this.idBusqueda = null;

    this.equipoService.listar().subscribe({
      next: (equipos) => {
        this.registros = [...equipos].sort((a, b) => a.id - b.id);
        this.ubicacionesDisponibles = Array.from(
          new Set(equipos.map((e) => e.ubicacion).filter(Boolean))
        ).sort();
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor =
          'No se pudo conectar con el backend en http://localhost:8080/equipos. Verifique que Spring Boot esté en ejecución.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  consultarPorId(): void {
    this.errorServidor = '';
    this.mensajeExito = '';

    if (this.idBusqueda === null || Number.isNaN(Number(this.idBusqueda)) || Number(this.idBusqueda) <= 0) {
      this.errorServidor = 'Ingrese un ID numérico válido mayor a cero para consultar.';
      return;
    }

    const id = Number(this.idBusqueda);
    this.cargando = true;

    this.equipoService.obtenerPorId(id).subscribe({
      next: (equipo) => {
        this.registros = [equipo];
        this.seleccionado = equipo;
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: (err: HttpErrorResponse) => {
        this.cargando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No se encontró ningún equipo con el ID #${id}.`;
        this.cdr.markForCheck();
      }
    });
  }

  filtrarPorUbicacion(): void {
    this.mensajeExito = '';
    if (!this.ubicacionFiltro) {
      this.cargarEquipos();
      return;
    }

    this.cargando = true;
    this.errorServidor = '';

    this.equipoService.buscarPorUbicacion(this.ubicacionFiltro).subscribe({
      next: (equipos) => {
        this.registros = [...equipos].sort((a, b) => a.id - b.id);
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor = 'No fue posible filtrar los equipos por ubicación.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  ver(item: Equipo): void {
    this.errorServidor = '';
    this.equipoService.obtenerPorId(item.id).subscribe({
      next: (fresco) => {
        this.seleccionado = fresco;
        this.cdr.markForCheck();
      },
      error: () => {
        this.seleccionado = item;
        this.cdr.markForCheck();
      }
    });
  }

  cerrar(): void {
    this.seleccionado = null;
  }

  solicitarEliminar(item: Equipo): void {
    this.errorServidor = '';
    this.mensajeExito = '';
    this.porEliminar = item;
  }

  cancelarEliminar(): void {
    this.porEliminar = null;
  }

  confirmarEliminar(): void {
    if (!this.porEliminar) return;

    const objetivo = this.porEliminar;
    this.procesandoEliminacion = true;
    this.errorServidor = '';

    this.equipoService.eliminar(objetivo.id).subscribe({
      next: () => {
        this.procesandoEliminacion = false;
        this.porEliminar = null;
        this.mensajeExito = `Equipo ${objetivo.codigo} (#${objetivo.id}) eliminado correctamente de PostgreSQL.`;
        this.cargarEquipos(false);
      },
      error: (err: HttpErrorResponse) => {
        this.procesandoEliminacion = false;
        this.porEliminar = null;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No fue posible eliminar el equipo ${objetivo.codigo}.`;
        this.cdr.markForCheck();
      }
    });
  }

  contarPorEstado(estado: number): number {
    return this.registros.filter((e) => e.estado === estado).length;
  }

  textoEstado(estado: number | null): string {
    switch (estado) {
      case 1:
        return 'Disponible';
      case 2:
        return 'Alquilado';
      case 3:
        return 'En mantenimiento';
      default:
        return 'Inactivo';
    }
  }

  claseEstado(estado: number | null): string {
    switch (estado) {
      case 1:
        return 'badge badge-success';
      case 2:
        return 'badge badge-info';
      case 3:
        return 'badge';
      default:
        return 'badge badge-neutral';
    }
  }
}
