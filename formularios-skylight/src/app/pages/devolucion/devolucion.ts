import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  AlquilerResponse,
  Empleado,
  EntidadOpcion,
  RequestDevolucionAlquiler,
  ResponseLiquidacionAlquiler
} from '../../models/skylight.models';
import { AlquilerService } from '../../services/alquiler.service';
import { CatalogoService } from '../../services/catalogo.service';
import { ModalComponent } from '../../shared/components/modal/modal.component';

@Component({
  selector: 'app-devolucion',
  standalone: true,
  imports: [ReactiveFormsModule, FormsModule, RouterLink, ModalComponent],
  templateUrl: './devolucion.html',
  styleUrl: './devolucion.css'
})
export class Devolucion implements OnInit {
  private fb = inject(FormBuilder);
  private alquilerService = inject(AlquilerService);
  private catalogoService = inject(CatalogoService);
  private route = inject(ActivatedRoute);
  private cdr = inject(ChangeDetectorRef);

  alquileresVigentes: AlquilerResponse[] = [];
  alquileresFinalizados: AlquilerResponse[] = [];
  empleados: Empleado[] = [];
  mapaEntidades = new Map<number, EntidadOpcion>();

  filtroBusqueda = '';

  contratoSeleccionado: AlquilerResponse | null = null;
  actaLiquidacion: ResponseLiquidacionAlquiler | null = null;
  historicoSeleccionado: AlquilerResponse | null = null;

  cargando = true;
  procesando = false;
  errorCarga = '';
  errorServidor = '';

  formulario = this.fb.group({
    alquilerId: [null as number | null, Validators.required],
    fechaRetorno: [this.obtenerFechaHoraLocalActual(), Validators.required],
    horometroRetorno: [0, [Validators.required, Validators.min(0)]],
    condicionEquipo: ['CONFORME' as 'CONFORME' | 'CON_FALLA', Validators.required],
    decisionGarantia: ['DEVOLVER' as 'DEVOLVER' | 'EJECUTAR', Validators.required],
    empleadoInspectorId: [null as number | null],
    observacionesInspeccion: [
      '',
      [Validators.required, Validators.minLength(5), Validators.maxLength(300)]
    ]
  });

  ngOnInit(): void {
    const preseleccionId = Number(this.route.snapshot.queryParamMap.get('alquilerId'));
    this.cargarDatos(Number.isFinite(preseleccionId) && preseleccionId > 0 ? preseleccionId : null);
  }

  cargarDatos(preseleccionId: number | null = null): void {
    this.cargando = true;
    this.errorCarga = '';

    forkJoin({
      alquileres: this.alquilerService.listar(),
      entidades: this.catalogoService.listarEntidadesDisponibles(),
      empleados: this.catalogoService.listarEmpleados()
    }).subscribe({
      next: ({ alquileres, entidades, empleados }) => {
        this.mapaEntidades.clear();
        for (const ent of entidades) {
          this.mapaEntidades.set(ent.entidadId, ent);
        }

        const ordenados = [...alquileres].sort((a, b) => b.id - a.id);
        this.alquileresVigentes = ordenados.filter((a) => a.estado === 1);
        this.alquileresFinalizados = ordenados.filter((a) => a.estado === 2);
        this.empleados = empleados.filter((e) => e.estado === 1);

        if (preseleccionId) {
          const encontrado = this.alquileresVigentes.find((a) => a.id === preseleccionId) ?? null;
          if (encontrado) {
            this.abrirModalDevolucion(encontrado);
          }
        }

        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorCarga =
          'No se pudieron cargar los contratos vigentes desde http://localhost:8080/alquileres.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  get vigentesFiltrados(): AlquilerResponse[] {
    const q = this.filtroBusqueda.trim().toLowerCase();
    if (!q) return this.alquileresVigentes;
    return this.alquileresVigentes.filter((alq) => {
      const codigoContrato = `alq-${alq.id}`;
      const cliente = this.nombreCliente(alq).toLowerCase();
      const doc = this.documentoCliente(alq).toLowerCase();
      const equipos = this.resumenEquipos(alq).toLowerCase();
      const lugar = (alq.detalles?.[0]?.lugar ?? '').toLowerCase();
      return (
        codigoContrato.includes(q) ||
        cliente.includes(q) ||
        doc.includes(q) ||
        equipos.includes(q) ||
        lugar.includes(q)
      );
    });
  }

  abrirModalDevolucion(contrato: AlquilerResponse): void {
    this.historicoSeleccionado = null;
    this.errorServidor = '';
    this.contratoSeleccionado = contrato;

    const salida = this.horometroSalidaActual;
    const fechaSugerida = this.obtenerFechaHoraRetornoSugerida(contrato.fechaInicio);

    this.formulario.reset({
      alquilerId: contrato.id,
      fechaRetorno: fechaSugerida,
      horometroRetorno: Number((salida + 24).toFixed(1)),
      condicionEquipo: 'CONFORME',
      decisionGarantia: 'DEVOLVER',
      empleadoInspectorId: null,
      observacionesInspeccion: ''
    });
    this.formulario.get('decisionGarantia')?.enable();
  }

  cerrarModalDevolucion(): void {
    if (this.procesando) return;
    this.contratoSeleccionado = null;
    this.errorServidor = '';
  }

  alCambiarCondicion(): void {
    const cond = this.formulario.get('condicionEquipo')?.value;
    const controlGarantia = this.formulario.get('decisionGarantia');
    if (cond === 'CON_FALLA') {
      controlGarantia?.setValue('EJECUTAR');
      controlGarantia?.disable();
    } else {
      controlGarantia?.enable();
      controlGarantia?.setValue('DEVOLVER');
    }
  }

  get horometroSalidaActual(): number {
    return this.contratoSeleccionado?.detalles?.[0]?.horometroSalida ?? 0;
  }

  get horasOperadasEstimadas(): number {
    const ret = Number(this.formulario.get('horometroRetorno')?.value ?? 0);
    return Math.round((ret - this.horometroSalidaActual) * 10) / 10;
  }

  get diasMoraEstimados(): number {
    if (!this.contratoSeleccionado) return 0;
    const valorFecha = this.formulario.get('fechaRetorno')?.value;
    if (!valorFecha) return 0;
    const finPactado = new Date(this.contratoSeleccionado.fechaFin + 'T00:00:00');
    const fechaReal = new Date(valorFecha.slice(0, 10) + 'T00:00:00');
    const diffMs = fechaReal.getTime() - finPactado.getTime();
    const dias = Math.floor(diffMs / (1000 * 60 * 60 * 24));
    return Math.max(0, dias);
  }

  procesarLiquidacion(): void {
    this.errorServidor = '';
    this.actaLiquidacion = null;

    if (this.formulario.invalid || !this.contratoSeleccionado) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const fechaNormalizada =
      raw.fechaRetorno && raw.fechaRetorno.length === 16
        ? `${raw.fechaRetorno}:00`
        : (raw.fechaRetorno ?? `${new Date().toLocaleDateString('en-CA')}T18:00:00`);

    const request: RequestDevolucionAlquiler = {
      fechaRetorno: fechaNormalizada,
      horometroRetorno: Number(raw.horometroRetorno),
      condicionEquipo: raw.condicionEquipo ?? 'CONFORME',
      decisionGarantia:
        raw.condicionEquipo === 'CON_FALLA'
          ? 'EJECUTAR'
          : (raw.decisionGarantia ?? 'DEVOLVER'),
      observacionesInspeccion: (raw.observacionesInspeccion ?? '').trim(),
      empleadoInspectorId: raw.empleadoInspectorId ? Number(raw.empleadoInspectorId) : null
    };

    this.procesando = true;

    this.alquilerService.procesarDevolucion(this.contratoSeleccionado.id, request).subscribe({
      next: (acta) => {
        this.procesando = false;
        this.actaLiquidacion = acta;
        this.contratoSeleccionado = null;
        this.formulario.patchValue({ alquilerId: null });
        this.cargarDatos(null);
      },
      error: (err: HttpErrorResponse) => {
        this.procesando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No se pudo procesar la devolución y liquidación del contrato.';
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

  resumenEquipos(item: AlquilerResponse): string {
    if (!item.detalles || item.detalles.length === 0) return 'Sin equipo';
    return item.detalles.map((d) => `${d.codigoEquipo} (${d.nombreEquipo})`).join(', ');
  }

  totalUnidadesAccesorios(item: AlquilerResponse): number {
    if (!item.detalles) return 0;
    return item.detalles.reduce((acc, det) => {
      const sub = (det.productos ?? []).reduce((s, p) => s + (p.cantidad || 1), 0);
      return acc + sub;
    }, 0);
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

  claseGarantia(estado: number | null): string {
    switch (estado) {
      case 1:
        return 'badge badge-success';
      case 2:
        return 'badge badge-danger';
      default:
        return 'badge';
    }
  }

  verHistorico(item: AlquilerResponse): void {
    this.historicoSeleccionado = item;
  }

  cerrarHistorico(): void {
    this.historicoSeleccionado = null;
  }

  tieneError(campo: string): boolean {
    const control = this.formulario.get(campo);
    return !!control && control.invalid && control.touched;
  }

  private obtenerFechaHoraLocalActual(): string {
    const ahora = new Date();
    const fecha = ahora.toLocaleDateString('en-CA');
    const hh = String(ahora.getHours()).padStart(2, '0');
    const mm = String(ahora.getMinutes()).padStart(2, '0');
    return `${fecha}T${hh}:${mm}`;
  }

  private obtenerFechaHoraRetornoSugerida(fechaInicio: string): string {
    const hoy = new Date().toLocaleDateString('en-CA');
    const base = hoy >= fechaInicio ? hoy : fechaInicio;
    return `${base}T18:00`;
  }
}
