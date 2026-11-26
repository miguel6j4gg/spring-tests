import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  AlquilerResponse,
  EntidadOpcion
} from '../../../models/skylight.models';
import { AlquilerService } from '../../../services/alquiler.service';
import { CatalogoService } from '../../../services/catalogo.service';
import { ModalComponent } from '../../../shared/components/modal/modal.component';

@Component({
  selector: 'app-alquiler-list',
  standalone: true,
  imports: [RouterLink, ModalComponent],
  templateUrl: './alquiler-list.html',
  styleUrl: './alquiler-list.css'
})
export class AlquilerList implements OnInit {
  private alquilerService = inject(AlquilerService);
  private catalogoService = inject(CatalogoService);
  private cdr = inject(ChangeDetectorRef);

  registros: AlquilerResponse[] = [];
  mapaEntidades = new Map<number, EntidadOpcion>();

  cargando = true;
  procesando = false;
  errorServidor = '';
  mensajeExito = '';
  seleccionado: AlquilerResponse | null = null;

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.cargando = true;
    this.errorServidor = '';

    forkJoin({
      alquileres: this.alquilerService.listar(),
      entidades: this.catalogoService.listarEntidadesDisponibles()
    }).subscribe({
      next: ({ alquileres, entidades }) => {
        this.mapaEntidades.clear();
        for (const ent of entidades) {
          this.mapaEntidades.set(ent.entidadId, ent);
        }
        this.registros = [...alquileres].sort((a, b) => b.id - a.id);
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor =
          'No se pudo cargar el listado desde http://localhost:8080/alquileres. Verifique que el backend esté activo.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  nombreCliente(item: AlquilerResponse): string {
    const ent = this.mapaEntidades.get(item.entidadId);
    return ent ? ent.nombre : item.entidadCorreo ?? `Entidad #${item.entidadId}`;
  }

  documentoCliente(item: AlquilerResponse): string {
    const ent = this.mapaEntidades.get(item.entidadId);
    return ent ? ent.documento : '—';
  }

  telefonoCliente(item: AlquilerResponse): string {
    const ent = this.mapaEntidades.get(item.entidadId);
    return ent ? ent.telefono : '—';
  }

  resumenEquipos(item: AlquilerResponse): string {
    if (!item.detalles || item.detalles.length === 0) {
      return 'Sin equipos';
    }
    return item.detalles
      .map((d) => `${d.codigoEquipo} (${d.nombreEquipo})`)
      .join(', ');
  }

  lugarPrincipal(item: AlquilerResponse): string {
    return item.detalles?.[0]?.lugar || '—';
  }

  textoEstado(estado: number | null): string {
    switch (estado) {
      case 1:
        return 'Vigente';
      case 2:
        return 'Finalizado';
      default:
        return 'Pendiente';
    }
  }

  claseEstado(estado: number | null): string {
    switch (estado) {
      case 1:
        return 'badge badge-success';
      case 2:
        return 'badge badge-neutral';
      default:
        return 'badge';
    }
  }

  textoEstadoGarantia(estado: number | null): string {
    switch (estado) {
      case 0:
        return 'En custodia';
      case 1:
        return 'Devuelta';
      case 2:
        return 'Ejecutada';
      default:
        return 'No aplica';
    }
  }

  ver(item: AlquilerResponse): void {
    this.mensajeExito = '';
    this.seleccionado = item;
  }

  cerrar(): void {
    this.seleccionado = null;
  }

  finalizarAlquiler(item: AlquilerResponse): void {
    this.procesando = true;
    this.errorServidor = '';

    const hoy = new Date().toLocaleDateString('en-CA');
    const fechaBase = hoy >= item.fechaInicio ? hoy : item.fechaInicio;
    const detalle0 = item.detalles?.[0];
    const horometroFinal = detalle0
      ? Math.max(detalle0.horometroRetorno || 0, (detalle0.horometroSalida || 0) + 10)
      : null;

    this.alquilerService
      .actualizar(item.id, {
        estado: 2,
        estadoGarantia: 1,
        fechaDevolucionGarantia: fechaBase,
        fechaRetorno: `${fechaBase}T18:00:00`,
        horometroRetorno: horometroFinal
      })
      .subscribe({
        next: (actualizado) => {
          this.procesando = false;
          this.seleccionado = actualizado;
          this.registros = this.registros.map((r) =>
            r.id === actualizado.id ? actualizado : r
          );
          this.mensajeExito = `Contrato ALQ-${actualizado.id} finalizado y equipo liberado a Disponible en BD.`;
          this.cdr.markForCheck();
        },
        error: () => {
          this.procesando = false;
          this.errorServidor = 'No se pudo finalizar el contrato de alquiler.';
          this.cdr.markForCheck();
        }
      });
  }
}
