export const API_BASE_URL = 'http://localhost:8080';

// =====================================================
// CRUD 1: EQUIPOS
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
// CRUD 2: PRODUCTOS (REPUESTOS, FILTROS Y ACCESORIOS)
// =====================================================

export interface Producto {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string;
  categoria: string;
  tipoUso?: 'MANTENIMIENTO' | 'ACCESORIO' | string;
  precio: number;
  stock: number;
  estado: number;
}

export interface RequestProducto {
  codigo: string;
  nombre: string;
  descripcion: string;
  categoria: string;
  tipoUso: 'MANTENIMIENTO' | 'ACCESORIO' | string;
  precio: number;
  stock: number;
  estado: number;
}

// =====================================================
// CATÁLOGOS AUXILIARES (CLIENTES, EMPRESAS, EMPLEADOS)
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
// PROCESOS 1 Y 2: ALQUILERES Y DEVOLUCIÓN / LIQUIDACIÓN
// =====================================================

export interface ProductoAlquiladoResponse {
  producto: Producto;
  precio: number;
  cantidad: number;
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
  productos: { productoId: number; precio: number; cantidad: number }[];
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

export interface RequestCancelarAlquiler {
  motivo: string;
}

export interface RequestDevolucionAlquiler {
  fechaRetorno: string;
  horometroRetorno: number;
  condicionEquipo: 'CONFORME' | 'CON_FALLA';
  decisionGarantia: 'DEVOLVER' | 'EJECUTAR';
  observacionesInspeccion: string;
  empleadoInspectorId: number | null;
}

export interface ResponseLiquidacionAlquiler {
  alquiler: AlquilerResponse;
  diasPactados: number;
  diasReales: number;
  diasMora: number;
  horasOperadas: number;
  subtotalEquipos: number;
  subtotalAccesorios: number;
  recargoMora: number;
  montoGarantiaOriginal: number;
  montoGarantiaDevuelto: number;
  montoGarantiaEjecutado: number;
  totalLiquidado: number;
  condicionEquipo: string;
  resultadoOperativo: string;
  mantenimientoCorrectivoId: number | null;
}

// =====================================================
// PROCESO 3: MANTENIMIENTO TÉCNICO CON CONSUMO DE REPUESTOS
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
  estadoOrden?: number;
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

export interface RequestEjecutarMantenimiento {
  fechaRealizado: string | null;
  informeTecnico: string;
  nuevoHorometro: number | null;
  empleadoId: number | null;
  productoIdsAdicionales?: number[];
  cantidadAdicional?: number | null;
}

export interface RequestReprogramarMantenimiento {
  nuevaFechaProgramada: string;
  empleadoId: number | null;
  observaciones: string;
}

export interface RequestCancelarMantenimiento {
  motivo: string;
}

export interface ResponseProductoConsumido {
  codigoProducto: string;
  nombreProducto: string;
  totalUsos: number;
}
