import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { ProductoService } from '../../../services/producto.service';
import { RequestProducto } from '../../../models/skylight.models';

@Component({
  selector: 'app-producto-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './producto-form.html',
  styleUrl: './producto-form.css'
})
export class ProductoForm implements OnInit {
  private fb = inject(FormBuilder);
  private productoService = inject(ProductoService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private cdr = inject(ChangeDetectorRef);

  modoEdicion = false;
  productoId: number | null = null;
  cargandoRegistro = false;
  guardando = false;
  enviado = false;
  errorServidor = '';

  formulario = this.fb.group({
    tipoUso: ['MANTENIMIENTO' as 'MANTENIMIENTO' | 'ACCESORIO', Validators.required],
    codigo: ['', [
      Validators.required,
      Validators.pattern(/^[A-Za-z0-9-]{3,30}$/)
    ]],
    nombre: ['', [
      Validators.required,
      Validators.minLength(3),
      Validators.maxLength(120)
    ]],
    categoria: ['Filtros', [
      Validators.required,
      Validators.minLength(2),
      Validators.maxLength(60)
    ]],
    precio: [null as number | null, [
      Validators.required,
      Validators.min(0.01),
      Validators.max(100000)
    ]],
    stock: [10, [
      Validators.required,
      Validators.min(0),
      Validators.max(100000)
    ]],
    estado: [1, Validators.required],
    descripcion: ['', [
      Validators.required,
      Validators.minLength(5),
      Validators.maxLength(255)
    ]]
  });

  ngOnInit(): void {
    const paramId = this.route.snapshot.paramMap.get('id');
    if (paramId) {
      const id = Number(paramId);
      if (!Number.isNaN(id) && id > 0) {
        this.modoEdicion = true;
        this.productoId = id;
        this.cargarProductoExistente(id);
      }
    }
  }

  private cargarProductoExistente(id: number): void {
    this.cargandoRegistro = true;
    this.errorServidor = '';

    this.productoService.obtenerPorId(id).subscribe({
      next: (prod) => {
        this.formulario.patchValue({
          tipoUso: prod.tipoUso === 'ACCESORIO' ? 'ACCESORIO' : 'MANTENIMIENTO',
          codigo: prod.codigo,
          nombre: prod.nombre,
          categoria: prod.categoria || 'Filtros',
          precio: prod.precio,
          stock: prod.stock,
          estado: prod.estado ?? 1,
          descripcion: prod.descripcion || ''
        });
        this.cargandoRegistro = false;
        this.cdr.markForCheck();
      },
      error: (err: HttpErrorResponse) => {
        this.cargandoRegistro = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No se encontró el producto con ID #${id}.`;
        this.cdr.markForCheck();
      }
    });
  }

  enviar(): void {
    this.enviado = false;
    this.errorServidor = '';

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const raw = this.formulario.getRawValue();
    const request: RequestProducto = {
      tipoUso: raw.tipoUso ?? 'MANTENIMIENTO',
      codigo: (raw.codigo ?? '').trim().toUpperCase(),
      nombre: (raw.nombre ?? '').trim(),
      categoria: (raw.categoria ?? 'General').trim(),
      precio: Number(raw.precio),
      stock: Math.trunc(Number(raw.stock)),
      estado: Number(raw.estado),
      descripcion: (raw.descripcion ?? '').trim()
    };

    this.guardando = true;

    const peticion$ =
      this.modoEdicion && this.productoId !== null
        ? this.productoService.actualizar(this.productoId, request)
        : this.productoService.registrar(request);

    peticion$.subscribe({
      next: () => {
        this.guardando = false;
        this.enviado = true;
        this.cdr.markForCheck();
        setTimeout(() => {
          this.router.navigate(['/productos']);
        }, 1000);
      },
      error: (err: HttpErrorResponse) => {
        this.guardando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No se pudo guardar el producto en la base de datos.';
        this.cdr.markForCheck();
      }
    });
  }

  get prefijoSugerido(): string {
    return this.formulario.get('tipoUso')?.value === 'ACCESORIO' ? 'ACAL' : 'PDM';
  }

  get categoriasDisponibles(): string[] {
    return this.formulario.get('tipoUso')?.value === 'ACCESORIO'
      ? ['Cables de Potencia', 'Tableros ATS', 'Tanques Auxiliares', 'Remolques', 'Accesorios']
      : ['Filtros', 'Repuestos', 'Lubricantes'];
  }

  alCambiarTipo(): void {
    const categorias = this.categoriasDisponibles;
    const actual = this.formulario.get('categoria')?.value ?? '';
    if (!categorias.includes(actual)) {
      this.formulario.patchValue({ categoria: categorias[0] });
    }
    const codigo = (this.formulario.get('codigo')?.value ?? '').trim().toUpperCase();
    if (!this.modoEdicion && (!codigo || codigo === 'PDM' || codigo === 'ACAL')) {
      this.formulario.patchValue({ codigo: this.prefijoSugerido });
    }
  }

  tieneError(campo: string): boolean {
    const control = this.formulario.get(campo);
    return !!control && control.invalid && control.touched;
  }
}
