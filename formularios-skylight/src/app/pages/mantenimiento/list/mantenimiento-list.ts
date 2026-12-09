import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  Empleado,
  Equipo,
  MantenimientoResponse,
  Producto
} from '../../../models/skylight.models';
import { CatalogoService } from '../../../services/catalogo.service';
import { EquipoService } from '../../../services/equipo.service';
import { MantenimientoService } from '../../../services/mantenimiento.service';
import { ModalComponent } from '../../../shared/components/modal/modal.component';

@Component({
  selector: 'app-mantenimiento-list',
  standalone: true,
  imports: [RouterLink, FormsModule, ModalComponent],
  templateUrl: './mantenimiento-list.html',
  styleUrl: './mantenimiento-list.css'
})
export class MantenimientoList implements OnInit {
  private mantenimientoService = inject(MantenimientoService);
  private equipoService = inject(EquipoService);
  private catalogoService = inject(CatalogoService);
  private cdr = inject(ChangeDetectorRef);

  todosLosRegistros: MantenimientoResponse[] = [];
  registros: MantenimientoResponse[] = [];
  empleados: Empleado[] = [];
  productosDisponibles: Producto[] = [];

  mapaEquipos = new Map<number, Equipo>();
  mapaEmpleados = new Map<number, Empleado>();

  estadoFiltro = '';
  dniFiltro = '';
  tipoFiltro = 'Preventivo';

  cargando = true;
  procesando = false;
  errorServidor = '';
  mensajeExito = '';

  seleccionado: MantenimientoResponse | null = null;

  // Modal Ejecutar Mantenimiento
  porEjecutar: MantenimientoResponse | null = null;
  fechaEjecucion = new Date().toLocaleDateString('en-CA');
  tecnicoEjecucionId: number | null = null;
  nuevoHorometroEjecucion: number | null = null;
  informeTecnicoEjecucion = '';
  repuestosAdicionales = new Set<number>();
  cantidadRepuestoAdicional = 1;
  errorModalOperacion = '';

  // Modal Reprogramar
  porReprogramar: MantenimientoResponse | null = null;
  nuevaFechaReprogramada = this.calcularManana();
  tecnicoReprogramadoId: number | null = null;
  observacionReprogramacion = '';

  // Modal Cancelar
  porCancelar: MantenimientoResponse | null = null;
  motivoCancelacion = '';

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
    this.dniFiltro = '';

    forkJoin({
      mantenimientos: this.mantenimientoService.listar(),
      equipos: this.equipoService.listar(),
      empleados: this.catalogoService.listarEmpleados(),
      productos: this.catalogoService.listarProductosMantenimiento()
    }).subscribe({
      next: ({ mantenimientos, equipos, empleados, productos }) => {
        this.mapaEquipos.clear();
        for (const eq of equipos) {
          this.mapaEquipos.set(eq.id, eq);
        }
        this.mapaEmpleados.clear();
        for (const emp of empleados) {
          this.mapaEmpleados.set(emp.id, emp);
        }
        this.empleados = empleados.filter((e) => e.estado === 1);
        this.productosDisponibles = productos.filter((p) => p.estado === 1 && p.stock > 0);

        this.todosLosRegistros = [...mantenimientos].sort((a, b) => b.id - a.id);
        this.registros = [...this.todosLosRegistros];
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

  aplicarFiltroEstado(): void {
    if (!this.estadoFiltro) {
      this.registros = [...this.todosLosRegistros];
      return;
    }
    const est = Number(this.estadoFiltro);
    this.registros = this.todosLosRegistros.filter((m) => this.estadoEfectivo(m) === est);
  }

  filtrarPorTecnico(): void {
    this.errorServidor = '';
    this.mensajeExito = '';
    if (!this.dniFiltro) {
      this.cargarDatos();
      return;
    }

    this.cargando = true;
    this.mantenimientoService.buscarPorTecnicoYTipo(this.dniFiltro, this.tipoFiltro).subscribe({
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
            : 'No se encontraron órdenes para el técnico y tipo seleccionados.';
        this.cdr.markForCheck();
      }
    });
  }

  estadoEfectivo(item: MantenimientoResponse): number {
    if (item.estadoOrden) {
      return item.estadoOrden;
    }
    return item.fechaRealizado ? 2 : 1;
  }

  contarPorEstado(estado: number): number {
    return this.todosLosRegistros.filter((m) => this.estadoEfectivo(m) === estado).length;
  }

  nombreEquipo(item: MantenimientoResponse): string {
    const eq = this.mapaEquipos.get(item.equipoId);
    return eq ? `${eq.codigo} — ${eq.nombre}` : item.codigoEquipo;
  }

  modeloEquipo(item: MantenimientoResponse): string {
    const eq = this.mapaEquipos.get(item.equipoId);
    return eq ? `${eq.modelo} (${eq.ubicacion})` : '—';
  }

  horometroEquipoActual(item: MantenimientoResponse): number {
    return this.mapaEquipos.get(item.equipoId)?.horometro ?? 0;
  }

  nombreTecnico(item: MantenimientoResponse): string {
    if (!item.empleadoId) return 'Por asignar';
    const emp = this.mapaEmpleados.get(item.empleadoId);
    return emp ? `${emp.nombre} ${emp.apellido}` : `Técnico #${item.empleadoId}`;
  }

  cargoTecnico(item: MantenimientoResponse): string {
    if (!item.empleadoId) return '—';
    const emp = this.mapaEmpleados.get(item.empleadoId);
    return emp ? `${emp.cargo} (DNI: ${emp.dni})` : '—';
  }

  estadoMantenimiento(item: MantenimientoResponse): string {
    switch (this.estadoEfectivo(item)) {
      case 2:
        return 'Realizado';
      case 3:
        return 'Cancelado';
      default:
        return 'Programado';
    }
  }

  claseEstado(item: MantenimientoResponse): string {
    switch (this.estadoEfectivo(item)) {
      case 2:
        return 'badge badge-success';
      case 3:
        return 'badge badge-danger';
      default:
        return 'badge badge-info';
    }
  }

  tieneRepuestosEnOrden(item: MantenimientoResponse): boolean {
    return (item.detalles ?? []).some((d) => (d.productos ?? []).length > 0);
  }

  ver(item: MantenimientoResponse): void {
    this.errorServidor = '';
    this.seleccionado = item;
  }

  cerrar(): void {
    this.seleccionado = null;
  }

  // =====================================================
  // FLUJO 2: EJECUTAR MANTENIMIENTO CON CONSUMO DE STOCK
  // =====================================================
  abrirModalEjecutar(item: MantenimientoResponse): void {
    this.seleccionado = null;
    this.porEjecutar = item;
    this.fechaEjecucion = new Date().toLocaleDateString('en-CA');
    this.tecnicoEjecucionId = item.empleadoId ?? (this.empleados[0]?.id ?? null);
    this.nuevoHorometroEjecucion = this.horometroEquipoActual(item);
    this.informeTecnicoEjecucion = '';
    this.repuestosAdicionales.clear();
    this.cantidadRepuestoAdicional = 1;
    this.errorModalOperacion = '';
  }

  cerrarModalEjecutar(): void {
    this.porEjecutar = null;
    this.errorModalOperacion = '';
  }

  alternarRepuestoAdicional(id: number, marcado: boolean): void {
    if (marcado) {
      this.repuestosAdicionales.add(id);
    } else {
      this.repuestosAdicionales.delete(id);
    }
  }

  repuestoAdicionalMarcado(id: number): boolean {
    return this.repuestosAdicionales.has(id);
  }

  confirmarEjecucion(): void {
    if (!this.porEjecutar) return;

    const informe = this.informeTecnicoEjecucion.trim();
    if (informe.length < 5) {
      this.errorModalOperacion =
        'Ingrese el informe técnico de ejecución (mínimo 5 caracteres).';
      return;
    }

    this.procesando = true;
    this.errorModalOperacion = '';

    const idsAdicionales = Array.from(this.repuestosAdicionales);

    this.mantenimientoService
      .ejecutar(this.porEjecutar.id, {
        fechaRealizado: this.fechaEjecucion || null,
        informeTecnico: informe,
        nuevoHorometro:
          this.nuevoHorometroEjecucion !== null ? Number(this.nuevoHorometroEjecucion) : null,
        empleadoId: this.tecnicoEjecucionId ? Number(this.tecnicoEjecucionId) : null,
        productoIdsAdicionales: idsAdicionales.length > 0 ? idsAdicionales : undefined,
        cantidadAdicional:
          idsAdicionales.length > 0 ? Math.max(1, Number(this.cantidadRepuestoAdicional)) : undefined
      })
      .subscribe({
        next: (actualizado) => {
          this.procesando = false;
          this.porEjecutar = null;
          this.mensajeExito = `Orden MNT-${actualizado.id} ejecutada: stock de repuestos descontado y equipo ${actualizado.codigoEquipo} liberado a Disponible.`;
          this.cargarDatos(false);
        },
        error: (err: HttpErrorResponse) => {
          this.procesando = false;
          this.errorModalOperacion =
            typeof err.error === 'string' && err.error
              ? err.error
              : 'No se pudo culminar la orden de mantenimiento.';
          this.cdr.markForCheck();
        }
      });
  }

  // =====================================================
  // FLUJO 3: REPROGRAMAR ORDEN PENDIENTE
  // =====================================================
  abrirModalReprogramar(item: MantenimientoResponse): void {
    this.seleccionado = null;
    this.porReprogramar = item;
    this.nuevaFechaReprogramada = this.calcularManana();
    this.tecnicoReprogramadoId = item.empleadoId ?? null;
    this.observacionReprogramacion = '';
    this.errorModalOperacion = '';
  }

  cerrarModalReprogramar(): void {
    this.porReprogramar = null;
    this.errorModalOperacion = '';
  }

  confirmarReprogramacion(): void {
    if (!this.porReprogramar) return;

    if (!this.nuevaFechaReprogramada) {
      this.errorModalOperacion = 'Seleccione la nueva fecha programada.';
      return;
    }

    this.procesando = true;
    this.errorModalOperacion = '';

    this.mantenimientoService
      .reprogramar(this.porReprogramar.id, {
        nuevaFechaProgramada: this.nuevaFechaReprogramada,
        empleadoId: this.tecnicoReprogramadoId ? Number(this.tecnicoReprogramadoId) : null,
        observaciones: this.observacionReprogramacion.trim()
      })
      .subscribe({
        next: (actualizado) => {
          this.procesando = false;
          this.porReprogramar = null;
          this.mensajeExito = `Orden MNT-${actualizado.id} reprogramada para el ${actualizado.fechaProgramada}.`;
          this.cargarDatos(false);
        },
        error: (err: HttpErrorResponse) => {
          this.procesando = false;
          this.errorModalOperacion =
            typeof err.error === 'string' && err.error
              ? err.error
              : 'No se pudo reprogramar la orden de mantenimiento.';
          this.cdr.markForCheck();
        }
      });
  }

  // =====================================================
  // FLUJO 4: CANCELAR ORDEN Y RESTAURAR DISPONIBILIDAD
  // =====================================================
  abrirModalCancelar(item: MantenimientoResponse): void {
    this.seleccionado = null;
    this.porCancelar = item;
    this.motivoCancelacion = '';
    this.errorModalOperacion = '';
  }

  cerrarModalCancelar(): void {
    this.porCancelar = null;
    this.errorModalOperacion = '';
  }

  confirmarCancelacion(): void {
    if (!this.porCancelar) return;

    const motivo = this.motivoCancelacion.trim();
    if (motivo.length < 5) {
      this.errorModalOperacion =
        'Indique el motivo de cancelación (mínimo 5 caracteres).';
      return;
    }

    this.procesando = true;
    this.errorModalOperacion = '';

    this.mantenimientoService.cancelar(this.porCancelar.id, { motivo }).subscribe({
      next: (actualizado) => {
        this.procesando = false;
        this.porCancelar = null;
        this.mensajeExito = `Orden MNT-${actualizado.id} cancelada sin consumo de insumos. El equipo ${actualizado.codigoEquipo} volvió a Disponible.`;
        this.cargarDatos(false);
      },
      error: (err: HttpErrorResponse) => {
        this.procesando = false;
        this.errorModalOperacion =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No se pudo cancelar la orden de mantenimiento.';
        this.cdr.markForCheck();
      }
    });
  }

  private calcularManana(): string {
    const f = new Date();
    f.setDate(f.getDate() + 1);
    return f.toLocaleDateString('en-CA');
  }
}
