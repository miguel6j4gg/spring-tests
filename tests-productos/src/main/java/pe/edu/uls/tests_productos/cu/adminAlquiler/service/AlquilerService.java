package pe.edu.uls.tests_productos.cu.adminAlquiler.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestActualizarAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestCancelarAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestDevolucionAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.DetalleEquiposProductosResponse;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.ResponseAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.ResponseLiquidacionAlquiler;
import pe.edu.uls.tests_productos.cu.adminProducto.response.ResponseProducto;
import pe.edu.uls.tests_productos.domain.entity.Alquiler;
import pe.edu.uls.tests_productos.domain.entity.AlquilerDetalle;
import pe.edu.uls.tests_productos.domain.entity.AlquilerDetalleProducto;
import pe.edu.uls.tests_productos.domain.entity.Empleado;
import pe.edu.uls.tests_productos.domain.entity.Entidad;
import pe.edu.uls.tests_productos.domain.entity.Equipo;
import pe.edu.uls.tests_productos.domain.entity.Mantenimiento;
import pe.edu.uls.tests_productos.domain.entity.MantenimientoDetalle;
import pe.edu.uls.tests_productos.domain.entity.Producto;
import pe.edu.uls.tests_productos.domain.repository.AlquilerRepository;
import pe.edu.uls.tests_productos.domain.repository.EmpleadoRepository;
import pe.edu.uls.tests_productos.domain.repository.EntidadRepository;
import pe.edu.uls.tests_productos.domain.repository.EquipoRepository;
import pe.edu.uls.tests_productos.domain.repository.MantenimientoRepository;
import pe.edu.uls.tests_productos.domain.repository.ProductoRepository;

@Service
public class AlquilerService {

    private final AlquilerRepository alquilerRepository;
    private final EntidadRepository entidadRepository;
    private final EquipoRepository equipoRepository;
    private final ProductoRepository productoRepository;
    private final MantenimientoRepository mantenimientoRepository;
    private final EmpleadoRepository empleadoRepository;

    public AlquilerService(
            AlquilerRepository alquilerRepository,
            EntidadRepository entidadRepository,
            EquipoRepository equipoRepository,
            ProductoRepository productoRepository,
            MantenimientoRepository mantenimientoRepository,
            EmpleadoRepository empleadoRepository) {

        this.alquilerRepository = alquilerRepository;
        this.entidadRepository = entidadRepository;
        this.equipoRepository = equipoRepository;
        this.productoRepository = productoRepository;
        this.mantenimientoRepository = mantenimientoRepository;
        this.empleadoRepository = empleadoRepository;
    }

    @Transactional
    public Alquiler registrarAlquilerConLock(RequestAlquiler request) {
        return procesarRegistroAlquiler(request, true);
    }

    @Transactional
    public Alquiler registrarAlquilerSinLock(RequestAlquiler request) {
        return procesarRegistroAlquiler(request, false);
    }

    @Transactional
    public Alquiler registrarAlquiler(RequestAlquiler request) {
        return registrarAlquilerConLock(request);
    }

    private Alquiler procesarRegistroAlquiler(RequestAlquiler request, boolean usarBloqueo) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La solicitud de alquiler no puede ser nula");
        }
        if (request.fechaInicio() == null || request.fechaFin() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Las fechas de inicio y fin del alquiler son obligatorias");
        }
        if (request.fechaFin().isBefore(request.fechaInicio())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de fin no puede ser anterior a la fecha de inicio");
        }
        if (request.montoGarantia() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto de garantía no puede ser negativo");
        }

        Entidad entidad = entidadRepository.findById(request.entidadId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Entidad / Cliente no encontrado con ID: " + request.entidadId()));

        if (entidad.getEstado() != null && entidad.getEstado() == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El cliente o empresa seleccionado se encuentra inactivo");
        }

        if (request.detalles() == null || request.detalles().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El alquiler debe tener al menos un detalle de equipo");
        }

        Alquiler alquiler = new Alquiler();
        alquiler.setFechaInicio(request.fechaInicio());
        alquiler.setFechaFin(request.fechaFin());
        alquiler.setEstado(request.estado() != null ? request.estado() : 1);
        alquiler.setEntidad(entidad);
        alquiler.setMontoGarantia(request.montoGarantia());
        alquiler.setTipoGarantia(request.tipoGarantia() != null && !request.tipoGarantia().isBlank()
                ? request.tipoGarantia().trim()
                : "efectivo");
        alquiler.setEstadoGarantia(request.estadoGarantia() != null ? request.estadoGarantia() : 0);
        alquiler.setFechaDevolucionGarantia(request.fechaDevolucionGarantia());
        alquiler.setObservacionesGarantia(request.observacionesGarantia());

        for (RequestAlquiler.DetalleAlquilerRequest detalleRequest : request.detalles()) {
            if (detalleRequest.cantidad() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La cantidad del detalle debe ser mayor a cero");
            }
            if (detalleRequest.precioUnitario() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El precio pactado del equipo debe ser mayor a cero");
            }
            if (detalleRequest.horometroSalida() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El horómetro de salida no puede ser negativo");
            }
            if (detalleRequest.lugar() == null || detalleRequest.lugar().trim().isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El lugar u obra de destino del equipo es obligatorio");
            }

            Equipo equipo = usarBloqueo
                    ? equipoRepository.findByIdWithLock(detalleRequest.equipoId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Equipo no encontrado con ID: " + detalleRequest.equipoId()))
                    : equipoRepository.findByIdSinLock(detalleRequest.equipoId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Equipo no encontrado con ID: " + detalleRequest.equipoId()));

            if (equipo.getEstado() != null && equipo.getEstado() != 1) {
                String descripcionEstado = switch (equipo.getEstado()) {
                    case 2 -> "Alquilado";
                    case 3 -> "En mantenimiento";
                    default -> "Inactivo";
                };
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El equipo '" + equipo.getNombre() + "' (Código: " + equipo.getCodigo()
                                + ") no se encuentra disponible para alquiler. Estado actual: "
                                + descripcionEstado + " (" + equipo.getEstado() + ")");
            }

            try {
                Thread.sleep(800);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            equipo.setEstado(2); // 2 = Alquilado
            equipoRepository.save(equipo);

            AlquilerDetalle detalle = new AlquilerDetalle();
            detalle.setEquipo(equipo);
            detalle.setCantidad(detalleRequest.cantidad());
            detalle.setPrecioUnitario(detalleRequest.precioUnitario());
            detalle.setHorometroSalida(detalleRequest.horometroSalida());
            detalle.setHorometroRetorno(detalleRequest.horometroRetorno());
            detalle.setFechaSalida(detalleRequest.fechaSalida() != null
                    ? detalleRequest.fechaSalida()
                    : request.fechaInicio().atTime(8, 0));
            detalle.setFechaRetornoEstimada(detalleRequest.fechaRetornoEstimada() != null
                    ? detalleRequest.fechaRetornoEstimada()
                    : request.fechaFin().atTime(18, 0));
            detalle.setFechaRetorno(detalleRequest.fechaRetorno());
            detalle.setLugar(detalleRequest.lugar().trim());
            detalle.setObservaciones(detalleRequest.observaciones());

            for (AlquilerDetalleProducto detalleProducto : crearDetalleProductos(detalleRequest, usarBloqueo)) {
                detalle.agregarProducto(detalleProducto);
            }

            alquiler.agregarDetalle(detalle);
        }

        return alquilerRepository.save(alquiler);
    }

    private List<AlquilerDetalleProducto> crearDetalleProductos(
            RequestAlquiler.DetalleAlquilerRequest detalleRequest,
            boolean usarBloqueo) {

        List<AlquilerDetalleProducto> detalleProductos = new ArrayList<>();

        if (detalleRequest.productos() != null && !detalleRequest.productos().isEmpty()) {
            for (RequestAlquiler.DetalleAlquilerRequest.ProductoAlquilerRequest item : detalleRequest.productos()) {
                if (item.cantidad() != null && item.cantidad() <= 0) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "La cantidad solicitada del accesorio debe ser mayor a cero");
                }
                int cantSolicitada = item.cantidad() != null ? item.cantidad() : 1;
                Producto producto = reservarProductoAccesorio(item.productoId(), cantSolicitada, usarBloqueo);
                detalleProductos.add(detalleProducto(producto, item.precio(), cantSolicitada));
            }
            return detalleProductos;
        }

        if (detalleRequest.productoIds() != null && !detalleRequest.productoIds().isEmpty()) {
            for (Integer pId : detalleRequest.productoIds()) {
                if (pId == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID de producto accesorio inválido");
                }
                Producto producto = reservarProductoAccesorio(pId, 1, usarBloqueo);
                detalleProductos.add(detalleProducto(producto, null, 1));
            }
        }
        return detalleProductos;
    }

    private Producto reservarProductoAccesorio(int productoId, int cantidadSolicitada, boolean usarBloqueo) {
        Producto producto = (usarBloqueo
                ? productoRepository.findByIdWithLock(productoId)
                : productoRepository.findById(productoId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado con ID: " + productoId));

        if (producto.getEstado() != null && producto.getEstado() == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El accesorio '" + producto.getNombre() + "' se encuentra inactivo para despacho");
        }

        if (producto.getStock() <= 0 || producto.getStock() < cantidadSolicitada) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cantidad de productos insuficiente. El producto '" + producto.getNombre()
                            + "' no cuenta con stock suficiente (Solicitado: " + cantidadSolicitada
                            + ", Stock: " + producto.getStock() + ")");
        }

        if (usarBloqueo) {
            producto.setStock(producto.getStock() - cantidadSolicitada);
            productoRepository.save(producto);
        }

        return producto;
    }

    private AlquilerDetalleProducto detalleProducto(Producto producto, Double precio, int cantidad) {
        AlquilerDetalleProducto detalleProducto = new AlquilerDetalleProducto();
        detalleProducto.setProducto(producto);
        detalleProducto.setPrecio(precio != null && precio > 0 ? precio : producto.getPrecio());
        detalleProducto.setCantidad(cantidad);
        return detalleProducto;
    }

    @Transactional(readOnly = true)
    public Alquiler obtenerAlquiler(int id) {
        return alquilerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alquiler no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Alquiler> listarAlquileres() {
        return alquilerRepository.findAll();
    }

    // =========================================================================
    // FLUJO ALTERNATIVO PROCESO 1: CANCELAR / ANULAR CONTRATO DE ALQUILER
    // =========================================================================
    @Transactional
    public Alquiler cancelarAlquiler(int id, RequestCancelarAlquiler request) {
        Alquiler alquiler = alquilerRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alquiler no encontrado con ID: " + id));

        if (request == null || request.motivo() == null || request.motivo().trim().length() < 5) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar un motivo válido de al menos 5 caracteres para cancelar el contrato");
        }

        if (alquiler.getEstado() != null && alquiler.getEstado() == 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede cancelar el contrato ALQ-" + id + " porque ya fue finalizado y liquidado");
        }
        if (alquiler.getEstado() != null && alquiler.getEstado() == 3) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El contrato ALQ-" + id + " ya se encuentra cancelado");
        }

        alquiler.setEstado(3); // 3 = Cancelado
        alquiler.setEstadoGarantia(1); // Garantía liberada/devuelta por anulación
        alquiler.setFechaDevolucionGarantia(LocalDate.now());
        alquiler.setObservacionesGarantia("ANULACIÓN DE CONTRATO: " + request.motivo().trim());

        if (alquiler.getDetalles() != null) {
            for (AlquilerDetalle d : alquiler.getDetalles()) {
                Equipo eq = d.getEquipo();
                if (eq != null) {
                    Equipo eqLock = equipoRepository.findByIdWithLock(eq.getId()).orElse(eq);
                    if (eqLock.getEstado() != null && eqLock.getEstado() == 2) {
                        eqLock.setEstado(1);
                        equipoRepository.save(eqLock);
                    }
                }
                reponerStockAccesorios(d);
                d.setObservaciones((d.getObservaciones() != null ? d.getObservaciones() + " | " : "")
                        + "Cancelado: " + request.motivo().trim());
            }
        }

        return alquilerRepository.save(alquiler);
    }

    // =========================================================================
    // PROCESO DE NEGOCIO 2: DEVOLUCIÓN, INSPECCIÓN TÉCNICA Y LIQUIDACIÓN
    // =========================================================================
    @Transactional
    public ResponseLiquidacionAlquiler procesarDevolucionYLiquidacion(int id, RequestDevolucionAlquiler request) {
        Alquiler alquiler = alquilerRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Contrato de alquiler no encontrado con ID: " + id));

        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de devolución son obligatorios");
        }

        if (alquiler.getEstado() != null && alquiler.getEstado() == 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El contrato ALQ-" + id + " ya fue devuelto y liquidado previamente");
        }
        if (alquiler.getEstado() != null && alquiler.getEstado() == 3) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede procesar devolución de un contrato cancelado (ALQ-" + id + ")");
        }

        if (request.fechaRetorno() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha y hora de retorno es obligatoria");
        }
        if (alquiler.getFechaInicio() != null
                && request.fechaRetorno().toLocalDate().isBefore(alquiler.getFechaInicio())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Fecha de retorno inválida: no puede ser anterior a la fecha de inicio del alquiler ("
                            + alquiler.getFechaInicio() + ")");
        }
        if (request.horometroRetorno() == null || request.horometroRetorno() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El horómetro de retorno es obligatorio y no puede ser negativo");
        }

        String condicion = request.condicionEquipo() != null
                ? request.condicionEquipo().trim().toUpperCase(Locale.ROOT)
                : "";
        if (!condicion.equals("CONFORME") && !condicion.equals("CON_FALLA")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La condición del equipo debe ser 'CONFORME' o 'CON_FALLA'");
        }

        String decisionGarantia = request.decisionGarantia() != null
                ? request.decisionGarantia().trim().toUpperCase(Locale.ROOT)
                : "";
        if (!decisionGarantia.equals("DEVOLVER") && !decisionGarantia.equals("EJECUTAR")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La decisión sobre la garantía debe ser 'DEVOLVER' o 'EJECUTAR'");
        }

        if (request.observacionesInspeccion() == null || request.observacionesInspeccion().trim().length() < 5) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe registrar las observaciones técnicas de inspección (mínimo 5 caracteres)");
        }

        Empleado inspector = null;
        if (request.empleadoInspectorId() != null) {
            inspector = empleadoRepository.findById(request.empleadoInspectorId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Técnico inspector no encontrado con ID: " + request.empleadoInspectorId()));
        }

        long diasPactados = Math.max(1, ChronoUnit.DAYS.between(
                alquiler.getFechaInicio(),
                alquiler.getFechaFin() != null ? alquiler.getFechaFin() : alquiler.getFechaInicio().plusDays(1)));
        long diasReales = Math.max(1, ChronoUnit.DAYS.between(
                alquiler.getFechaInicio(),
                request.fechaRetorno().toLocalDate()));
        long diasMora = Math.max(0, diasReales - diasPactados);

        double subtotalEquipos = 0.0;
        double subtotalAccesorios = 0.0;
        double horasOperadas = 0.0;
        Integer mantenimientoGeneradoId = null;

        if (alquiler.getDetalles() == null || alquiler.getDetalles().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El contrato no posee equipos asociados para procesar devolución");
        }

        for (AlquilerDetalle d : alquiler.getDetalles()) {
            if (request.horometroRetorno() < d.getHorometroSalida()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Horómetro de retorno inválido (" + request.horometroRetorno()
                                + " h): no puede ser menor al horómetro de salida registrado ("
                                + d.getHorometroSalida() + " h)");
            }

            horasOperadas += (request.horometroRetorno() - d.getHorometroSalida());
            subtotalEquipos += (d.getPrecioUnitario() * Math.max(1, d.getCantidad()));

            if (d.getProductos() != null) {
                for (AlquilerDetalleProducto adp : d.getProductos()) {
                    subtotalAccesorios += adp.getPrecio() * adp.getCantidad();
                }
            }

            d.setFechaRetorno(request.fechaRetorno());
            d.setHorometroRetorno(request.horometroRetorno());
            d.setObservaciones((d.getObservaciones() != null ? d.getObservaciones() + " | " : "")
                    + "Inspección retorno [" + condicion + "]: " + request.observacionesInspeccion().trim());

            reponerStockAccesorios(d);

            Equipo eq = d.getEquipo();
            if (eq != null) {
                Equipo eqLock = equipoRepository.findByIdWithLock(eq.getId()).orElse(eq);
                eqLock.setHorometro(Math.max(eqLock.getHorometro(), request.horometroRetorno()));

                if (condicion.equals("CON_FALLA")) {
                    eqLock.setEstado(3); // 3 = Pasa directamente a En mantenimiento
                    equipoRepository.save(eqLock);

                    Mantenimiento correctivo = new Mantenimiento();
                    correctivo.setEquipo(eqLock);
                    correctivo.setEmpleado(inspector);
                    correctivo.setFechaSolicitud(LocalDate.now());
                    correctivo.setFechaProgramada(LocalDate.now().plusDays(1));
                    correctivo.setTipo("Correctivo");
                    correctivo.setEstadoOrden(1);
                    correctivo.setObservaciones("Generado por devolución con incidencia del contrato ALQ-"
                            + alquiler.getId() + ": " + request.observacionesInspeccion().trim());

                    MantenimientoDetalle detCorrectivo = new MantenimientoDetalle();
                    detCorrectivo.setCantidad(1);
                    detCorrectivo.setDescripcion("Revisión y reparación correctiva post-alquiler ("
                            + eqLock.getCodigo() + ")");
                    detCorrectivo.setObservaciones(request.observacionesInspeccion().trim());
                    detCorrectivo.setProductos(List.of());
                    correctivo.agregarDetalle(detCorrectivo);

                    Mantenimiento guardado = mantenimientoRepository.save(correctivo);
                    mantenimientoGeneradoId = guardado.getId();
                } else {
                    eqLock.setEstado(1); // 1 = Disponible
                    equipoRepository.save(eqLock);
                }
            }
        }

        double tarifaDiariaEstimada = subtotalEquipos / (double) diasPactados;
        double recargoMora = diasMora > 0
                ? Math.round(tarifaDiariaEstimada * 1.25 * diasMora * 100.0) / 100.0
                : 0.0;

        double garantiaOriginal = alquiler.getMontoGarantia() != null ? alquiler.getMontoGarantia() : 0.0;
        boolean ejecutarGarantia = condicion.equals("CON_FALLA") || decisionGarantia.equals("EJECUTAR");

        double montoGarantiaEjecutado = ejecutarGarantia ? garantiaOriginal : 0.0;
        double montoGarantiaDevuelto = ejecutarGarantia ? 0.0 : garantiaOriginal;

        alquiler.setEstado(2); // 2 = Finalizado
        alquiler.setEstadoGarantia(ejecutarGarantia ? 2 : 1);
        alquiler.setFechaDevolucionGarantia(request.fechaRetorno().toLocalDate());
        alquiler.setObservacionesGarantia((ejecutarGarantia
                ? "GARANTÍA EJECUTADA (" + condicion + "): "
                : "GARANTÍA DEVUELTA CONFORME: ") + request.observacionesInspeccion().trim());

        Alquiler alquilerGuardado = alquilerRepository.save(alquiler);

        double totalLiquidado = Math.round((subtotalEquipos + subtotalAccesorios + recargoMora) * 100.0) / 100.0;
        String resultadoOperativo = condicion.equals("CON_FALLA")
                ? "Equipo enviado a Mantenimiento Correctivo (Orden MNT-" + mantenimientoGeneradoId
                        + ") y garantía ejecutada."
                : "Equipo reincorporado como Disponible a flota, accesorios devueltos a stock y contrato cerrado.";

        return new ResponseLiquidacionAlquiler(
                convertirAResponse(alquilerGuardado),
                diasPactados,
                diasReales,
                diasMora,
                Math.round(horasOperadas * 100.0) / 100.0,
                Math.round(subtotalEquipos * 100.0) / 100.0,
                Math.round(subtotalAccesorios * 100.0) / 100.0,
                recargoMora,
                garantiaOriginal,
                montoGarantiaDevuelto,
                montoGarantiaEjecutado,
                totalLiquidado,
                condicion,
                resultadoOperativo,
                mantenimientoGeneradoId);
    }

    private void reponerStockAccesorios(AlquilerDetalle detalle) {
        if (detalle.getProductos() == null) {
            return;
        }
        for (AlquilerDetalleProducto adp : detalle.getProductos()) {
            Producto prod = adp.getProducto();
            if (prod != null) {
                int cantReponer = adp.getCantidad();
                Producto prodLock = productoRepository.findByIdWithLock(prod.getId()).orElse(prod);
                prodLock.setStock(prodLock.getStock() + cantReponer);
                productoRepository.save(prodLock);
            }
        }
    }

    @Transactional
    public Alquiler actualizarAlquiler(int id, RequestActualizarAlquiler request) {
        Alquiler alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alquiler no encontrado con ID: " + id));

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El cuerpo de la solicitud no puede ser nulo");
        }

        boolean estadoPrevioVigente = alquiler.getEstado() != null && alquiler.getEstado() == 1;
        boolean camposActualizados = false;

        if (request.fechaFin() != null) {
            if (alquiler.getFechaInicio() != null && request.fechaFin().isBefore(alquiler.getFechaInicio())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La fecha de fin no puede ser anterior a la fecha de inicio");
            }
            alquiler.setFechaFin(request.fechaFin());
            camposActualizados = true;
        }

        if (request.estado() != null) {
            alquiler.setEstado(request.estado());
            camposActualizados = true;

            if (request.estado() == 2 && alquiler.getDetalles() != null) {
                for (AlquilerDetalle d : alquiler.getDetalles()) {
                    Equipo eq = d.getEquipo();
                    if (eq != null) {
                        eq.setEstado(1);
                        if (request.horometroRetorno() != null && request.horometroRetorno() > eq.getHorometro()) {
                            eq.setHorometro(request.horometroRetorno());
                        }
                        equipoRepository.save(eq);
                    }
                    if (estadoPrevioVigente) {
                        reponerStockAccesorios(d);
                    }
                }
            }
        }

        if (request.estadoGarantia() != null) {
            alquiler.setEstadoGarantia(request.estadoGarantia());
            camposActualizados = true;
        }

        if (request.fechaDevolucionGarantia() != null) {
            alquiler.setFechaDevolucionGarantia(request.fechaDevolucionGarantia());
            camposActualizados = true;
        }

        if (request.observacionesGarantia() != null) {
            alquiler.setObservacionesGarantia(request.observacionesGarantia());
            camposActualizados = true;
        }

        if (request.fechaRetorno() != null || request.horometroRetorno() != null) {
            if (request.fechaRetorno() != null && alquiler.getFechaInicio() != null
                    && request.fechaRetorno().toLocalDate().isBefore(alquiler.getFechaInicio())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Fecha de retorno inválida: no puede ser anterior a la fecha de inicio del alquiler");
            }

            if (alquiler.getDetalles() != null) {
                for (AlquilerDetalle d : alquiler.getDetalles()) {
                    if (request.horometroRetorno() != null && request.horometroRetorno() < d.getHorometroSalida()) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "El horómetro de retorno no puede ser menor al horómetro de salida");
                    }
                    if (request.fechaRetorno() != null) {
                        d.setFechaRetorno(request.fechaRetorno());
                    }
                    if (request.horometroRetorno() != null) {
                        d.setHorometroRetorno(request.horometroRetorno());
                    }
                }
            }
            camposActualizados = true;
        }

        if (!camposActualizados) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe proporcionar al menos un campo válido para actualizar");
        }

        return alquilerRepository.save(alquiler);
    }

    @Transactional(readOnly = true)
    public List<Alquiler> buscarPorEntidadYEquipo(int entidadId, int equipoId) {
        if (!entidadRepository.existsById(entidadId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Cliente / Entidad no encontrado con ID: " + entidadId);
        }
        if (!equipoRepository.existsById(equipoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado con ID: " + equipoId);
        }

        List<Alquiler> resultados = alquilerRepository.findAlquileresPorEntidadYEquipo(entidadId, equipoId);
        if (resultados.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontraron alquileres para la entidad ID " + entidadId + " y equipo ID " + equipoId);
        }
        return resultados;
    }

    @Transactional(readOnly = true)
    public List<Alquiler> buscarPorModeloEquipo(String modelo) {
        if (modelo == null || modelo.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El parámetro 'modelo' no puede estar vacío");
        }

        List<Alquiler> resultados = alquilerRepository.findAlquileresPorModeloEquipo(modelo.trim());
        if (resultados.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontraron alquileres para el modelo de equipo: " + modelo);
        }
        return resultados;
    }

    @Transactional(readOnly = true)
    public DetalleEquiposProductosResponse obtenerDetalleEquiposProductos(int id) {
        Alquiler alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alquiler no encontrado con ID: " + id));

        List<DetalleEquiposProductosResponse.ItemDetalleResponse> items = alquiler.getDetalles() != null
                ? alquiler.getDetalles().stream().map(d -> {
                    List<DetalleEquiposProductosResponse.ProductoAsociadoResponse> prods = d.getProductos() != null
                            ? d.getProductos().stream()
                                    .map(p -> new DetalleEquiposProductosResponse.ProductoAsociadoResponse(
                                            p.getProducto().getId(),
                                            p.getProducto().getCodigo(),
                                            p.getProducto().getNombre(),
                                            p.getPrecio(),
                                            p.getCantidad()))
                                    .toList()
                            : List.of();

                    return new DetalleEquiposProductosResponse.ItemDetalleResponse(
                            d.getId(),
                            d.getEquipo() != null ? d.getEquipo().getId() : 0,
                            d.getEquipo() != null ? d.getEquipo().getCodigo() : "",
                            d.getEquipo() != null ? d.getEquipo().getNombre() : "",
                            d.getEquipo() != null ? d.getEquipo().getModelo() : "",
                            d.getHorometroSalida(),
                            d.getHorometroRetorno(),
                            prods);
                }).toList()
                : List.of();

        return new DetalleEquiposProductosResponse(alquiler.getId(), items);
    }

    public ResponseAlquiler convertirAResponse(Alquiler alquiler) {
        List<ResponseAlquiler.DetalleAlquilerResponse> detalles = alquiler.getDetalles() != null
                ? alquiler.getDetalles().stream().map(this::convertirDetalle).toList()
                : List.of();

        return new ResponseAlquiler(
                alquiler.getId(),
                alquiler.getFechaInicio(),
                alquiler.getFechaFin(),
                alquiler.getEstado(),
                alquiler.getEntidad() != null ? alquiler.getEntidad().getId() : 0,
                alquiler.getEntidad() != null ? alquiler.getEntidad().getCorreo() : null,
                alquiler.getMontoGarantia() != null ? alquiler.getMontoGarantia() : 0.0,
                alquiler.getTipoGarantia(),
                alquiler.getEstadoGarantia(),
                alquiler.getFechaDevolucionGarantia(),
                alquiler.getObservacionesGarantia(),
                detalles);
    }

    private ResponseAlquiler.DetalleAlquilerResponse convertirDetalle(AlquilerDetalle detalle) {
        List<ResponseAlquiler.DetalleAlquilerResponse.ProductoAlquiladoResponse> productos = detalle
                .getProductos() != null
                        ? detalle.getProductos().stream()
                                .map(detalleProducto -> new ResponseAlquiler.DetalleAlquilerResponse.ProductoAlquiladoResponse(
                                        convertirProducto(detalleProducto.getProducto()),
                                        detalleProducto.getPrecio(),
                                        detalleProducto.getCantidad()))
                                .toList()
                        : List.of();

        return new ResponseAlquiler.DetalleAlquilerResponse(
                detalle.getId(),
                detalle.getEquipo() != null ? detalle.getEquipo().getId() : 0,
                detalle.getEquipo() != null ? detalle.getEquipo().getCodigo() : "",
                detalle.getEquipo() != null ? detalle.getEquipo().getNombre() : "",
                productos,
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getHorometroSalida(),
                detalle.getHorometroRetorno(),
                detalle.getFechaSalida(),
                detalle.getFechaRetornoEstimada(),
                detalle.getFechaRetorno(),
                detalle.getLugar(),
                detalle.getObservaciones());
    }

    private ResponseProducto convertirProducto(Producto producto) {
        if (producto == null) {
            return null;
        }
        return new ResponseProducto(
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getCategoria(),
                producto.getTipoUso(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getEstado());
    }
}
