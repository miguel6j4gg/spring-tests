import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { EquipoService } from '../../../services/equipo.service';
import { RequestEquipo } from '../../../models/skylight.models';

@Component({
  selector: 'app-equipo-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './equipo-form.html',
  styleUrl: './equipo-form.css'
})
export class EquipoForm implements OnInit {
  private fb = inject(FormBuilder);
  private equipoService = inject(EquipoService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private cdr = inject(ChangeDetectorRef);

  modoEdicion = false;
  equipoId: number | null = null;
  cargandoRegistro = false;
  guardando = false;
  enviado = false;
  errorServidor = '';
  estadoOriginal: number | null = null;

  formulario = this.fb.group({
    codigo: ['', [
      Validators.required,
      Validators.pattern(/^[A-Za-z0-9-]{3,30}$/)
    ]],
    nombre: ['', [
      Validators.required,
      Validators.minLength(3),
      Validators.maxLength(100)
    ]],
    modelo: ['', [
      Validators.required,
      Validators.minLength(2),
      Validators.maxLength(80)
    ]],
    potencia: [null as number | null, [
      Validators.required,
      Validators.min(1),
      Validators.max(5000)
    ]],
    horometro: [0, [
      Validators.required,
      Validators.min(0),
      Validators.max(1000000)
    ]],
    combustible: ['Diesel', Validators.required],
    ubicacion: ['', [
      Validators.required,
      Validators.minLength(2),
      Validators.maxLength(80)
    ]],
    estado: [1, Validators.required]
  });

  ngOnInit(): void {
    const paramId = this.route.snapshot.paramMap.get('id');
    if (paramId) {
      const id = Number(paramId);
      if (!Number.isNaN(id) && id > 0) {
        this.modoEdicion = true;
        this.equipoId = id;
        this.cargarEquipoExistente(id);
      }
    }
  }

  private cargarEquipoExistente(id: number): void {
    this.cargandoRegistro = true;
    this.errorServidor = '';

    this.equipoService.obtenerPorId(id).subscribe({
      next: (equipo) => {
        const estadoActual = equipo.estado ?? 1;
        this.estadoOriginal = estadoActual;
        this.formulario.patchValue({
          codigo: equipo.codigo,
          nombre: equipo.nombre,
          modelo: equipo.modelo,
          potencia: equipo.potencia,
          horometro: equipo.horometro,
          combustible: equipo.combustible || 'Diesel',
          ubicacion: equipo.ubicacion,
          estado: estadoActual
        });
        // Solo Disponible (1) o Inactivo (0) permiten cambio manual.
        // Alquilado (2) y En mantenimiento (3) quedan bloqueados.
        const controlEstado = this.formulario.get('estado');
        if (estadoActual === 1 || estadoActual === 0) {
          controlEstado?.enable();
        } else {
          controlEstado?.disable();
        }
        this.cargandoRegistro = false;
        this.cdr.markForCheck();
      },
      error: (err: HttpErrorResponse) => {
        this.cargandoRegistro = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No se encontró el equipo con ID #${id}.`;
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
    const request: RequestEquipo = {
      codigo: (raw.codigo ?? '').trim().toUpperCase(),
      nombre: (raw.nombre ?? '').trim(),
      modelo: (raw.modelo ?? '').trim(),
      potencia: Number(raw.potencia),
      horometro: Number(raw.horometro),
      combustible: raw.combustible ?? 'Diesel',
      ubicacion: (raw.ubicacion ?? '').trim(),
      // Al registrar, el estado es siempre Disponible (1).
      // Al editar, solo Disponible (1) o Inactivo (0) permiten cambio;
      // Alquilado (2) y En mantenimiento (3) conservan su estado original.
      estado: !this.modoEdicion
        ? 1
        : this.estadoEditable
          ? Number(raw.estado)
          : (this.estadoOriginal ?? Number(raw.estado))
    };

    this.guardando = true;

    const peticion$ =
      this.modoEdicion && this.equipoId !== null
        ? this.equipoService.actualizar(this.equipoId, request)
        : this.equipoService.registrar(request);

    peticion$.subscribe({
      next: () => {
        this.guardando = false;
        this.enviado = true;
        this.cdr.markForCheck();
        setTimeout(() => {
          this.router.navigate(['/equipos']);
        }, 1000);
      },
      error: (err: HttpErrorResponse) => {
        this.guardando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No se pudo guardar el equipo en la base de datos.';
        this.cdr.markForCheck();
      }
    });
  }

  tieneError(campo: string): boolean {
    const control = this.formulario.get(campo);
    return !!control && control.invalid && control.touched;
  }

  get estadoEditable(): boolean {
    return (
      this.estadoOriginal === null ||
      this.estadoOriginal === 1 ||
      this.estadoOriginal === 0
    );
  }

  textoEstado(valor: number | null): string {
    switch (valor) {
      case 1: return 'Disponible';
      case 2: return 'Alquilado';
      case 3: return 'En mantenimiento';
      case 0: return 'Inactivo / Baja';
      default: return '—';
    }
  }
}
