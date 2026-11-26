export const API_BASE_URL = 'http://localhost:8080';

// =====================================================
// EQUIPOS
// =====================================================

export interface Equipo {
  id: number;
  codigo: string;
  nombre: string;
  modelo: string;
  potencia: number;
  horometro: number;
  ubicacion: string;
  combustible: string;
  estado: number;
}

export interface RequestEquipo {
  codigo: string;
  nombre: string;
  modelo: string;
  potencia: number;
  horometro: number;
  ubicacion: string;
  combustible: string;
  estado: number;
}

// =====================================================
// CATÁLOGOS RELACIONADOS (CLIENTES, EMPRESAS, PRODUCTOS, EMPLEADOS)
// =====================================================

export interface Cliente {
  id: number;
  entidadId: number;
  documento: string;
  nombre: string;
  apellido: string;
  email: string | null;
  telefono: string | null;
  direccion: string | null;
  estado: number | null;
}

export interface Empresa {
  id: number;
  entidadId: number;
  ruc: string;
  razonSocial: string;
  contacto: string | null;
  telefono: string | null;
  direccion: string | null;
  correo: string | null;
  estado: number | null;
}

export interface EntidadOpcion {
  entidadId: number;
  etiqueta: string;
  documento: string;
  nombre: string;
  correo: string;
  telefono: string;
  tipo: 'Cliente' | 'Empresa';
}

export interface Producto {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string;
  categoria: string;
  precio: number;
  stock: number;
  estado: number;
}

export interface Empleado {
  id: number;
  dni: string;
  nombre: string;
  apellido: string;
  cargo: string;
  telefono: string;
  email: string;
  estado: number;
}

// =====================================================
// ALQUILERES (CABECERA - DETALLE)
// =====================================================

export interface ProductoAlquiladoResponse {
  producto: Producto;
  precio: number;
}

export interface DetalleAlquilerResponse {
  id: number;
  equipoId: number;
  codigoEquipo: string;
  nombreEquipo: string;
  productos: ProductoAlquiladoResponse[];
  cantidad: number;
  precioUnitario: number;
  horometroSalida: number;
  horometroRetorno: number;
  fechaSalida: string | null;
  fechaRetornoEstimada: string | null;
  fechaRetorno: string | null;
  lugar: string;
  observaciones: string;
}

export interface AlquilerResponse {
  id: number;
  fechaInicio: string;
  fechaFin: string;
  estado: number;
  entidadId: number;
  entidadCorreo: string | null;
  montoGarantia: number;
  tipoGarantia: string | null;
  estadoGarantia: number | null;
  fechaDevolucionGarantia: string | null;
  observacionesGarantia: string | null;
  detalles: DetalleAlquilerResponse[];
}

export interface DetalleAlquilerRequest {
  equipoId: number;
  productoIds: number[];
  productos: { productoId: number; precio: number }[];
  cantidad: number;
  precioUnitario: number;
  horometroSalida: number;
  horometroRetorno: number;
  lugar: string;
  fechaSalida: string;
  fechaRetornoEstimada: string;
  fechaRetorno: string | null;
  observaciones: string;
}

export interface RequestAlquiler {
  fechaInicio: string;
  fechaFin: string;
  estado: number;
  entidadId: number;
  montoGarantia: number;
  tipoGarantia: string;
  estadoGarantia: number;
  fechaDevolucionGarantia: string | null;
  observacionesGarantia: string;
  detalles: DetalleAlquilerRequest[];
}

export interface RequestActualizarAlquiler {
  fechaFin?: string | null;
  estado?: number | null;
  estadoGarantia?: number | null;
  fechaDevolucionGarantia?: string | null;
  observacionesGarantia?: string | null;
  fechaRetorno?: string | null;
  horometroRetorno?: number | null;
}

// =====================================================
// MANTENIMIENTOS (CABECERA - DETALLE)
// =====================================================

export interface DetalleMantenimientoResponse {
  id: number;
  productos: Producto[];
  cantidad: number;
  descripcion: string;
  observaciones: string;
}

export interface MantenimientoResponse {
  id: number;
  fechaSolicitud: string;
  fechaProgramada: string;
  fechaRealizado: string | null;
  tipo: string;
  observaciones: string;
  equipoId: number;
  codigoEquipo: string;
  empleadoId: number | null;
  detalles: DetalleMantenimientoResponse[];
}

export interface DetalleMantenimientoRequest {
  productoIds: number[];
  cantidad: number;
  descripcion: string;
  observaciones: string;
}

export interface RequestMantenimiento {
  fechaSolicitud: string;
  fechaProgramada: string;
  fechaRealizado: string | null;
  tipo: string;
  observaciones: string;
  equipoId: number;
  empleadoId: number | null;
  detalles: DetalleMantenimientoRequest[];
}
