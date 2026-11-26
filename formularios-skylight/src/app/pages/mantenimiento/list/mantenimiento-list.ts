import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  Empleado,
  Equipo,
  MantenimientoResponse
} from '../../../models/skylight.models';
import { CatalogoService } from '../../../services/catalogo.service';
import { EquipoService } from '../../../services/equipo.service';
import { MantenimientoService } from '../../../services/mantenimiento.service';
import { ModalComponent } from '../../../shared/components/modal/modal.component';

@Component({
  selector: 'app-mantenimiento-list',
  standalone: true,
  imports: [RouterLink, ModalComponent],
  templateUrl: './mantenimiento-list.html',
  styleUrl: './mantenimiento-list.css'
})
export class MantenimientoList implements OnInit {
  private mantenimientoService = inject(MantenimientoService);
  private equipoService = inject(EquipoService);
  private catalogoService = inject(CatalogoService);
  private cdr = inject(ChangeDetectorRef);

  registros: MantenimientoResponse[] = [];
  mapaEquipos = new Map<number, Equipo>();
  mapaEmpleados = new Map<number, Empleado>();

  cargando = true;
  procesando = false;
  errorServidor = '';
  mensajeExito = '';
  seleccionado: MantenimientoResponse | null = null;

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.cargando = true;
    this.errorServidor = '';

    forkJoin({
      mantenimientos: this.mantenimientoService.listar(),
      equipos: this.equipoService.listar(),
      empleados: this.catalogoService.listarEmpleados()
    }).subscribe({
      next: ({ mantenimientos, equipos, empleados }) => {
        this.mapaEquipos.clear();
        for (const eq of equipos) {
          this.mapaEquipos.set(eq.id, eq);
        }
        this.mapaEmpleados.clear();
        for (const emp of empleados) {
          this.mapaEmpleados.set(emp.id, emp);
        }
        this.registros = [...mantenimientos].sort((a, b) => b.id - a.id);
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor =
          'No se pudo cargar el listado desde http://localhost:8080/mantenimientos. Verifique que el backend esté activo.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  nombreEquipo(item: MantenimientoResponse): string {
    const eq = this.mapaEquipos.get(item.equipoId);
    return eq ? `${eq.codigo} — ${eq.nombre}` : item.codigoEquipo;
  }

  modeloEquipo(item: MantenimientoResponse): string {
    const eq = this.mapaEquipos.get(item.equipoId);
    return eq ? `${eq.modelo} (${eq.ubicacion})` : '—';
  }

  nombreTecnico(item: MantenimientoResponse): string {
    if (!item.empleadoId) return 'Sin asignar';
    const emp = this.mapaEmpleados.get(item.empleadoId);
    return emp ? `${emp.nombre} ${emp.apellido}` : `Técnico #${item.empleadoId}`;
  }

  cargoTecnico(item: MantenimientoResponse): string {
    if (!item.empleadoId) return '—';
    const emp = this.mapaEmpleados.get(item.empleadoId);
    return emp ? `${emp.cargo} (DNI: ${emp.dni})` : '—';
  }

  estadoMantenimiento(item: MantenimientoResponse): string {
    return item.fechaRealizado ? 'Realizado' : 'Programado';
  }

  claseEstado(item: MantenimientoResponse): string {
    return item.fechaRealizado ? 'badge badge-success' : 'badge badge-info';
  }

  ver(item: MantenimientoResponse): void {
    this.mensajeExito = '';
    this.seleccionado = item;
  }

  cerrar(): void {
    this.seleccionado = null;
  }

  marcarRealizadoHoy(item: MantenimientoResponse): void {
    this.procesando = true;
    this.errorServidor = '';
    const hoy = new Date().toLocaleDateString('en-CA');

    this.mantenimientoService.actualizarFechaRealizado(item.id, hoy).subscribe({
      next: (actualizado) => {
        this.procesando = false;
        this.seleccionado = actualizado;
        this.registros = this.registros.map((r) =>
          r.id === actualizado.id ? actualizado : r
        );
        this.mensajeExito = `Orden MNT-${actualizado.id} actualizada con fecha de ejecución ${hoy}.`;
        this.cdr.markForCheck();
      },
      error: () => {
        this.procesando = false;
        this.errorServidor = 'No se pudo actualizar la fecha de realización.';
        this.cdr.markForCheck();
      }
    });
  }
}
