import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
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
  imports: [RouterLink, FormsModule, ModalComponent],
  templateUrl: './alquiler-list.html',
  styleUrl: './alquiler-list.css'
})
export class AlquilerList implements OnInit {
  private alquilerService = inject(AlquilerService);
  private catalogoService = inject(CatalogoService);
  private cdr = inject(ChangeDetectorRef);

  todosLosRegistros: AlquilerResponse[] = [];
  registros: AlquilerResponse[] = [];
  mapaEntidades = new Map<number, EntidadOpcion>();

  estadoFiltro = '';
  modeloBusqueda = '';

  cargando = true;
  procesando = false;
  errorServidor = '';
  mensajeExito = '';

  seleccionado: AlquilerResponse | null = null;
  porCancelar: AlquilerResponse | null = null;
  motivoCancelacion = '';
  errorCancelacion = '';

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(limpiarMensajes = true): void {
    this.cargando = true;
    this.errorServidor = '';
    if (limpiarMensajes) {
      this.mensajeExito = '';
    }
    this.estadoFiltro = '';
    this.modeloBusqueda = '';

    forkJoin({
      alquileres: this.alquilerService.listar(),
      entidades: this.catalogoService.listarEntidadesDisponibles()
    }).subscribe({
      next: ({ alquileres, entidades }) => {
        this.mapaEntidades.clear();
        for (const ent of entidades) {
          this.mapaEntidades.set(ent.entidadId, ent);
        }
        this.todosLosRegistros = [...alquileres].sort((a, b) => b.id - a.id);
        this.registros = [...this.todosLosRegistros];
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

  aplicarFiltroEstado(): void {
    if (!this.estadoFiltro) {
      this.registros = [...this.todosLosRegistros];
      return;
    }
    const estadoNum = Number(this.estadoFiltro);
    this.registros = this.todosLosRegistros.filter((r) => r.estado === estadoNum);
  }

  buscarPorModelo(): void {
    this.errorServidor = '';
    this.mensajeExito = '';
    const termino = this.modeloBusqueda.trim();
    if (!termino) {
      this.cargarDatos();
      return;
    }

    this.cargando = true;
    this.alquilerService.buscarPorModelo(termino).subscribe({
      next: (lista) => {
        this.registros = [...lista].sort((a, b) => b.id - a.id);
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: (err: HttpErrorResponse) => {
        this.cargando = false;
        this.registros = [];
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No se encontraron contratos para el modelo "${termino}".`;
        this.cdr.markForCheck();
      }
    });
  }

  contarPorEstado(estado: number): number {
    return this.todosLosRegistros.filter((r) => r.estado === estado).length;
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
      case 3:
        return 'Cancelado';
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
      case 3:
        return 'badge badge-danger';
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
    this.errorServidor = '';
    this.seleccionado = item;
  }

  cerrar(): void {
    this.seleccionado = null;
  }

  abrirModalCancelar(item: AlquilerResponse): void {
    this.seleccionado = null;
    this.porCancelar = item;
    this.motivoCancelacion = '';
    this.errorCancelacion = '';
  }

  cerrarModalCancelar(): void {
    this.porCancelar = null;
    this.motivoCancelacion = '';
    this.errorCancelacion = '';
  }

  confirmarCancelacion(): void {
    if (!this.porCancelar) return;

    const motivo = this.motivoCancelacion.trim();
    if (motivo.length < 5) {
      this.errorCancelacion = 'Ingrese un motivo válido de al menos 5 caracteres.';
      return;
    }

    this.procesando = true;
    this.errorCancelacion = '';

    this.alquilerService.cancelar(this.porCancelar.id, { motivo }).subscribe({
      next: (actualizado) => {
        this.procesando = false;
        this.porCancelar = null;
        this.mensajeExito = `Contrato ALQ-${actualizado.id} cancelado. El equipo volvió a estado Disponible y se repuso el stock de accesorios.`;
        this.cargarDatos(false);
      },
      error: (err: HttpErrorResponse) => {
        this.procesando = false;
        this.errorCancelacion =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No fue posible cancelar el contrato de alquiler.';
        this.cdr.markForCheck();
      }
    });
  }
}
