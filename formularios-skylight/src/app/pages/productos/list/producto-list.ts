import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Producto } from '../../../models/skylight.models';
import { ProductoService } from '../../../services/producto.service';
import { ModalComponent } from '../../../shared/components/modal/modal.component';

@Component({
  selector: 'app-producto-list',
  standalone: true,
  imports: [RouterLink, FormsModule, ModalComponent],
  templateUrl: './producto-list.html',
  styleUrl: './producto-list.css'
})
export class ProductoList implements OnInit {
  private productoService = inject(ProductoService);
  private cdr = inject(ChangeDetectorRef);

  registros: Producto[] = [];
  categoriasDisponibles: string[] = [];
  categoriaFiltro = '';
  tipoFiltro = '';
  todosLosRegistros: Producto[] = [];
  idBusqueda: number | null = null;

  cargando = true;
  procesandoEliminacion = false;
  errorServidor = '';
  mensajeExito = '';

  seleccionado: Producto | null = null;
  porEliminar: Producto | null = null;

  ngOnInit(): void {
    this.cargarProductos();
  }

  cargarProductos(limpiarMensajes = true): void {
    this.cargando = true;
    this.errorServidor = '';
    if (limpiarMensajes) {
      this.mensajeExito = '';
    }
    this.categoriaFiltro = '';
    this.tipoFiltro = '';
    this.idBusqueda = null;

    this.productoService.listar().subscribe({
      next: (productos) => {
        this.todosLosRegistros = [...productos].sort((a, b) => a.id - b.id);
        this.registros = [...this.todosLosRegistros];
        this.categoriasDisponibles = Array.from(
          new Set(productos.map((p) => p.categoria).filter(Boolean))
        ).sort();
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor =
          'No se pudo conectar con el backend en http://localhost:8080/productos. Verifique que Spring Boot esté en ejecución.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  consultarPorId(): void {
    this.errorServidor = '';
    this.mensajeExito = '';

    if (this.idBusqueda === null || Number.isNaN(Number(this.idBusqueda)) || Number(this.idBusqueda) <= 0) {
      this.errorServidor = 'Ingrese un ID numérico válido mayor a cero para consultar.';
      return;
    }

    const id = Number(this.idBusqueda);
    this.cargando = true;

    this.productoService.obtenerPorId(id).subscribe({
      next: (producto) => {
        this.registros = [producto];
        this.seleccionado = producto;
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: (err: HttpErrorResponse) => {
        this.cargando = false;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No se encontró ningún producto con el ID #${id}.`;
        this.cdr.markForCheck();
      }
    });
  }

  filtrarPorCategoria(): void {
    this.mensajeExito = '';
    if (!this.categoriaFiltro) {
      this.cargarProductos();
      return;
    }

    this.cargando = true;
    this.errorServidor = '';

    this.productoService.buscarPorCategoria(this.categoriaFiltro).subscribe({
      next: (productos) => {
        this.registros = [...productos].sort((a, b) => a.id - b.id);
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor = 'No fue posible filtrar los productos por categoría.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  ver(item: Producto): void {
    this.errorServidor = '';
    this.productoService.obtenerPorId(item.id).subscribe({
      next: (fresco) => {
        this.seleccionado = fresco;
        this.cdr.markForCheck();
      },
      error: () => {
        this.seleccionado = item;
        this.cdr.markForCheck();
      }
    });
  }

  cerrar(): void {
    this.seleccionado = null;
  }

  solicitarEliminar(item: Producto): void {
    this.errorServidor = '';
    this.mensajeExito = '';
    this.porEliminar = item;
  }

  cancelarEliminar(): void {
    this.porEliminar = null;
  }

  confirmarEliminar(): void {
    if (!this.porEliminar) return;

    const objetivo = this.porEliminar;
    this.procesandoEliminacion = true;
    this.errorServidor = '';

    this.productoService.eliminar(objetivo.id).subscribe({
      next: () => {
        this.procesandoEliminacion = false;
        this.porEliminar = null;
        this.mensajeExito = `Producto ${objetivo.codigo} (#${objetivo.id}) eliminado correctamente de PostgreSQL.`;
        this.cargarProductos(false);
      },
      error: (err: HttpErrorResponse) => {
        this.procesandoEliminacion = false;
        this.porEliminar = null;
        this.errorServidor =
          typeof err.error === 'string' && err.error
            ? err.error
            : `No fue posible eliminar el producto ${objetivo.codigo}.`;
        this.cdr.markForCheck();
      }
    });
  }

  filtrarPorTipo(): void {
    this.mensajeExito = '';
    this.errorServidor = '';
    this.categoriaFiltro = '';
    if (!this.tipoFiltro) {
      this.registros = [...this.todosLosRegistros];
      return;
    }
    this.cargando = true;
    this.productoService.buscarPorTipoUso(this.tipoFiltro).subscribe({
      next: (lista) => {
        this.registros = [...lista].sort((a, b) => a.id - b.id);
        this.cargando = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.errorServidor = 'No fue posible filtrar por clasificación.';
        this.cargando = false;
        this.cdr.markForCheck();
      }
    });
  }

  contarPorTipo(tipo: string): number {
    return this.todosLosRegistros.filter((p) => p.tipoUso === tipo && p.estado === 1).length;
  }

  textoTipo(tipo: string | undefined): string {
    return tipo === 'ACCESORIO' ? 'ACAL · Accesorio alquiler' : 'PDM · Mantenimiento';
  }

  claseTipo(tipo: string | undefined): string {
    return tipo === 'ACCESORIO' ? 'badge badge-info' : 'badge';
  }

  totalUnidadesStock(): number {
    return this.registros.reduce((acc, p) => acc + (p.stock || 0), 0);
  }

  productosStockCritico(): number {
    return this.registros.filter((p) => p.stock <= 5).length;
  }

  claseStock(stock: number): string {
    if (stock <= 0) return 'badge badge-danger';
    if (stock <= 5) return 'badge';
    return 'badge badge-success';
  }

  textoEstado(estado: number | null): string {
    return estado === 1 ? 'Activo' : 'Inactivo';
  }

  claseEstado(estado: number | null): string {
    return estado === 1 ? 'badge badge-info' : 'badge badge-neutral';
  }
}
