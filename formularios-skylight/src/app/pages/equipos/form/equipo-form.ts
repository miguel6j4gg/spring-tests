import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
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
export class EquipoForm {
  private fb = inject(FormBuilder);
  private equipoService = inject(EquipoService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  guardando = false;
  enviado = false;
  errorServidor = '';

  formulario = this.fb.group({
    codigo: ['', [
      Validators.required,
      Validators.pattern(/^[A-Za-z0-9-]{3,20}$/)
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
      Validators.minLength(3)
    ]],
    estado: [1, Validators.required]
  });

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
      estado: Number(raw.estado)
    };

    this.guardando = true;

    this.equipoService.registrar(request).subscribe({
      next: () => {
        this.guardando = false;
        this.enviado = true;
        this.cdr.markForCheck();
        setTimeout(() => {
          this.router.navigate(['/equipos']);
        }, 1100);
      },
      error: (err: HttpErrorResponse) => {
        this.guardando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : 'No se pudo registrar el equipo en la base de datos.';
        this.cdr.markForCheck();
      }
    });
  }

  tieneError(campo: string): boolean {
    const control = this.formulario.get(campo);
    return !!control && control.invalid && control.touched;
  }
}
