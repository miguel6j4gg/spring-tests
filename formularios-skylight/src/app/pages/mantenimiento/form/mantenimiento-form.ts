import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  Empleado,
  Equipo,
  Producto,
  RequestMantenimiento
} from '../../../models/skylight.models';
import { CatalogoService } from '../../../services/catalogo.service';
import { EquipoService } from '../../../services/equipo.service';
import { MantenimientoService } from '../../../services/mantenimiento.service';

const fechaPosteriorAHoy = (
  control: AbstractControl
): ValidationErrors | null => {
  if (!control.value) return null;

  const fecha = new Date(control.value + 'T00:00:00');
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);

  return fecha > hoy ? null : { fechaNoPosterior: true };
};

@Component({
  selector: 'app-mantenimiento-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './mantenimiento-form.html',
  styleUrl: './mantenimiento-form.css'
})
export class MantenimientoForm implements OnInit {
  private fb = inject(FormBuilder);
  private mantenimientoService = inject(MantenimientoService);
  private equipoService = inject(EquipoService);
  private catalogoService = inject(CatalogoService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  equipos: Equipo[] = [];
  empleados: Empleado[] = [];
  productos: Producto[] = [];
  productosSeleccionados = new Set<number>();

  cargandoCatalogos = true;
  guardando = false;
  enviado = false;
  errorServidor = '';

  hoy = new Date().toLocaleDateString('en-CA');
  manana = this.calcularManana();

  formulario = this.fb.group({
    equipoId: [null as number | null, Validators.required],
    empleadoId: [null as number | null, Validators.required],
    tipo: ['Preventivo', Validators.required],
    fechaProgramada: [this.manana, [Validators.required, fechaPosteriorAHoy]],
    observaciones: [
      '',
      [Validators.required, Validators.minLength(8), Validators.maxLength(250)]
    ],
    cantidad: [1, [Validators.required, Validators.min(1), Validators.max(100)]],
    descripcionDetalle: [
      '',
      [Validators.required, Validators.minLength(10), Validators.maxLength(300)]
    ],
    observacionesDetalle: ['Ejecución conforme a protocolo técnico del fabricante']
  });

  ngOnInit(): void {
    forkJoin({
      equipos: this.equipoService.listar(),
      empleados: this.catalogoService.listarEmpleados(),
      productos: this.catalogoService.listarProductosMantenimiento()
    }).subscribe({
      next: ({ equipos, empleados, productos }) => {
        this.equipos = equipos.filter((e) => e.estado !== 0);
        this.empleados = empleados.filter((emp) => emp.estado === 1);
        this.productos = productos.filter((p) => p.estado === 1 && p.stock > 0);
        this.cargandoCatalogos = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor =
          'No se pudieron cargar equipos, técnicos y repuestos desde el backend.';
        this.cargandoCatalogos = false;
        this.cdr.markForCheck();
      }
    });
  }

  private calcularManana(): string {
    const fecha = new Date();
    fecha.setDate(fecha.getDate() + 1);
    return fecha.toLocaleDateString('en-CA');
  }

  etiquetaEstadoEquipo(estado: number): string {
    switch (estado) {
      case 1:
        return 'Disponible';
      case 2:
        return 'ALQUILADO EN OBRA';
      case 3:
        return 'En mantenimiento';
      default:
        return 'Inactivo';
    }
  }

  alternarProducto(productoId: number, marcado: boolean): void {
    if (marcado) {
      this.productosSeleccionados.add(productoId);
    } else {
      this.productosSeleccionados.delete(productoId);
    }
  }

  estaSeleccionado(productoId: number): boolean {
    return this.productosSeleccionados.has(productoId);
  }

  enviar(): void {
    this.enviado = false;
    this.errorServidor = '';

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const idsProductos = Array.from(this.productosSeleccionados);

    const request: RequestMantenimiento = {
      fechaSolicitud: this.hoy,
      fechaProgramada: raw.fechaProgramada ?? this.manana,
      fechaRealizado: null,
      tipo: raw.tipo ?? 'Preventivo',
      observaciones: (raw.observaciones ?? '').trim(),
      equipoId: Number(raw.equipoId),
      empleadoId: raw.empleadoId ? Number(raw.empleadoId) : null,
      detalles: [
        {
          productoIds: idsProductos,
          cantidad: Number(raw.cantidad),
          descripcion: (raw.descripcionDetalle ?? '').trim(),
          observaciones: (raw.observacionesDetalle ?? '').trim()
        }
      ]
    };

    this.guardando = true;

    this.mantenimientoService.registrar(request).subscribe({
      next: () => {
        this.guardando = false;
        this.enviado = true;
        this.cdr.markForCheck();
        setTimeout(() => {
          this.router.navigate(['/mantenimiento']);
        }, 1100);
      },
      error: (err: HttpErrorResponse) => {
        this.guardando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No se pudo registrar la orden de mantenimiento.';
        this.cdr.markForCheck();
      }
    });
  }

  tieneError(campo: string): boolean {
    const control = this.formulario.get(campo);
    return !!control && control.invalid && control.touched;
  }
}
