import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  EntidadOpcion,
  Equipo,
  Producto,
  RequestAlquiler
} from '../../../models/skylight.models';
import { AlquilerService } from '../../../services/alquiler.service';
import { CatalogoService } from '../../../services/catalogo.service';
import { EquipoService } from '../../../services/equipo.service';

const validarPeriodoAlquiler: ValidatorFn = (
  control: AbstractControl
): ValidationErrors | null => {
  const inicio = control.get('fechaInicio')?.value;
  const fin = control.get('fechaFin')?.value;

  if (!inicio || !fin) return null;

  return new Date(fin + 'T00:00:00') > new Date(inicio + 'T00:00:00')
    ? null
    : { periodoInvalido: true };
};

@Component({
  selector: 'app-alquiler-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './alquiler-form.html',
  styleUrl: './alquiler-form.css'
})
export class AlquilerForm implements OnInit {
  private fb = inject(FormBuilder);
  private alquilerService = inject(AlquilerService);
  private equipoService = inject(EquipoService);
  private catalogoService = inject(CatalogoService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  entidades: EntidadOpcion[] = [];
  equiposDisponibles: Equipo[] = [];
  productosDisponibles: Producto[] = [];
  cantidadesAccesorios = new Map<number, number>();

  cargandoCatalogos = true;
  guardando = false;
  enviado = false;
  errorServidor = '';

  hoy = new Date().toLocaleDateString('en-CA');

  formulario = this.fb.group(
    {
      entidadId: [null as number | null, Validators.required],
      fechaInicio: [this.hoy, Validators.required],
      fechaFin: ['', Validators.required],

      montoGarantia: [1500, [Validators.required, Validators.min(0)]],
      tipoGarantia: ['efectivo', Validators.required],
      observacionesGarantia: ['Garantía en custodia según contrato'],

      equipoId: [null as number | null, Validators.required],
      precioUnitario: [1200, [Validators.required, Validators.min(1)]],
      horometroSalida: [0, [Validators.required, Validators.min(0)]],
      lugar: ['', [Validators.required, Validators.minLength(4)]],
      observaciones: [
        '',
        [Validators.required, Validators.minLength(10), Validators.maxLength(250)]
      ]
    },
    { validators: validarPeriodoAlquiler }
  );

  ngOnInit(): void {
    forkJoin({
      entidades: this.catalogoService.listarEntidadesDisponibles(),
      equipos: this.equipoService.listar(),
      productos: this.catalogoService.listarAccesoriosAlquiler()
    }).subscribe({
      next: ({ entidades, equipos, productos }) => {
        this.entidades = entidades;
        this.equiposDisponibles = equipos.filter((e) => e.estado === 1);
        this.productosDisponibles = productos.filter((p) => p.stock > 0 && p.estado === 1);
        this.cargandoCatalogos = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor =
          'No se pudieron cargar los catálogos desde el backend. Verifique que Spring Boot esté ejecutándose en el puerto 8080.';
        this.cargandoCatalogos = false;
        this.cdr.markForCheck();
      }
    });
  }

  alCambiarEquipo(): void {
    const id = Number(this.formulario.get('equipoId')?.value);
    const equipo = this.equiposDisponibles.find((e) => e.id === id);
    if (equipo) {
      this.formulario.patchValue({
        horometroSalida: equipo.horometro
      });
    }
  }

  alternarProducto(producto: Producto, marcado: boolean): void {
    if (marcado) {
      this.cantidadesAccesorios.set(producto.id, 1);
    } else {
      this.cantidadesAccesorios.delete(producto.id);
    }
  }

  estaSeleccionado(productoId: number): boolean {
    return this.cantidadesAccesorios.has(productoId);
  }

  obtenerCantidad(productoId: number): number {
    return this.cantidadesAccesorios.get(productoId) ?? 1;
  }

  cambiarCantidad(producto: Producto, valorRaw: string | number): void {
    if (!this.estaSeleccionado(producto.id)) return;
    const numero = Math.floor(Number(valorRaw));
    if (!Number.isFinite(numero) || numero < 1) {
      this.cantidadesAccesorios.set(producto.id, 1);
      return;
    }
    const ajustado = Math.min(Math.max(1, numero), Math.max(1, producto.stock));
    this.cantidadesAccesorios.set(producto.id, ajustado);
  }

  ajustarCantidad(producto: Producto, delta: number): void {
    if (!this.estaSeleccionado(producto.id)) return;
    const actual = this.obtenerCantidad(producto.id);
    this.cambiarCantidad(producto, actual + delta);
  }

  enviar(): void {
    this.enviado = false;
    this.errorServidor = '';

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const idsProductos = Array.from(this.cantidadesAccesorios.keys());
    const itemsProductos = idsProductos.map((idProd) => {
      const prod = this.productosDisponibles.find((p) => p.id === idProd);
      const maxStock = prod ? Math.max(1, prod.stock) : 1;
      const cant = Math.min(Math.max(1, this.obtenerCantidad(idProd)), maxStock);
      return {
        productoId: idProd,
        precio: prod ? prod.precio : 0,
        cantidad: cant
      };
    });

    const request: RequestAlquiler = {
      fechaInicio: raw.fechaInicio ?? this.hoy,
      fechaFin: raw.fechaFin ?? this.hoy,
      estado: 1,
      entidadId: Number(raw.entidadId),
      montoGarantia: Number(raw.montoGarantia),
      tipoGarantia: raw.tipoGarantia ?? 'efectivo',
      estadoGarantia: 0,
      fechaDevolucionGarantia: null,
      observacionesGarantia: (raw.observacionesGarantia ?? '').trim(),
      detalles: [
        {
          equipoId: Number(raw.equipoId),
          productoIds: idsProductos,
          productos: itemsProductos,
          cantidad: 1,
          precioUnitario: Number(raw.precioUnitario),
          horometroSalida: Number(raw.horometroSalida),
          horometroRetorno: 0,
          lugar: (raw.lugar ?? '').trim(),
          fechaSalida: `${raw.fechaInicio}T08:00:00`,
          fechaRetornoEstimada: `${raw.fechaFin}T18:00:00`,
          fechaRetorno: null,
          observaciones: (raw.observaciones ?? '').trim()
        }
      ]
    };

    this.guardando = true;

    this.alquilerService.registrar(request).subscribe({
      next: () => {
        this.guardando = false;
        this.enviado = true;
        this.cdr.markForCheck();
        setTimeout(() => {
          this.router.navigate(['/alquiler']);
        }, 1200);
      },
      error: (err: HttpErrorResponse) => {
        this.guardando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'Ocurrió un error al registrar el contrato de alquiler.';
        if (err.status === 409) {
          forkJoin({
            equipos: this.equipoService.listar(),
            productos: this.catalogoService.listarAccesoriosAlquiler()
          }).subscribe({
            next: ({ equipos, productos }) => {
              this.equiposDisponibles = equipos.filter((e) => e.estado === 1);
              this.productosDisponibles = productos.filter((p) => p.stock > 0 && p.estado === 1);
              this.cdr.markForCheck();
            }
          });
        }
        this.cdr.markForCheck();
      }
    });
  }

  tieneError(campo: string): boolean {
    const control = this.formulario.get(campo);
    return !!control && control.invalid && control.touched;
  }

  get periodoInvalido(): boolean {
    return (
      !!this.formulario.errors?.['periodoInvalido'] &&
      (this.formulario.get('fechaInicio')?.touched ?? false) &&
      (this.formulario.get('fechaFin')?.touched ?? false)
    );
  }
}
