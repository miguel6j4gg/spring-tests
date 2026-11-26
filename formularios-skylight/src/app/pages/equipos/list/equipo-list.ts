import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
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

  cargando = true;
  errorServidor = '';
  seleccionado: Equipo | null = null;

  ngOnInit(): void {
    this.cargarEquipos();
  }

  cargarEquipos(): void {
    this.cargando = true;
    this.errorServidor = '';
    this.ubicacionFiltro = '';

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

  filtrarPorUbicacion(): void {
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

  ver(item: Equipo): void {
    this.seleccionado = item;
  }

  cerrar(): void {
    this.seleccionado = null;
  }
}
