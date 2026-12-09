package pe.edu.uls.tests_productos.cu.adminMantenimiento.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestCancelarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestEjecutarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestReprogramarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.response.ResponseProductoConsumido;
import pe.edu.uls.tests_productos.domain.entity.Empleado;
import pe.edu.uls.tests_productos.domain.entity.Equipo;
import pe.edu.uls.tests_productos.domain.entity.Mantenimiento;
import pe.edu.uls.tests_productos.domain.entity.MantenimientoDetalle;
import pe.edu.uls.tests_productos.domain.entity.Producto;
import pe.edu.uls.tests_productos.domain.repository.EmpleadoRepository;
import pe.edu.uls.tests_productos.domain.repository.EquipoRepository;
import pe.edu.uls.tests_productos.domain.repository.MantenimientoRepository;
import pe.edu.uls.tests_productos.domain.repository.ProductoRepository;

@Service
public class MantenimientoService {

    private final MantenimientoRepository mantenimientoRepository;
    private final EquipoRepository equipoRepository;
    private final ProductoRepository productoRepository;
    private final EmpleadoRepository empleadoRepository;

    public MantenimientoService(
            MantenimientoRepository mantenimientoRepository,
            EquipoRepository equipoRepository,
            ProductoRepository productoRepository,
            EmpleadoRepository empleadoRepository) {

        this.mantenimientoRepository = mantenimientoRepository;
        this.equipoRepository = equipoRepository;
        this.productoRepository = productoRepository;
        this.empleadoRepository = empleadoRepository;
    }

    // =========================================================================
    // FLUJO 1: PROGRAMAR / REGISTRAR ORDEN DE MANTENIMIENTO
    // =========================================================================
    @Transactional
    public Mantenimiento registrarMantenimiento(RequestMantenimiento request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La solicitud de mantenimiento no puede ser nula");
        }

        if (request.fechaProgramada() == null || !request.fechaProgramada().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha programada debe ser posterior al día de hoy");
        }

        if (request.tipo() == null || request.tipo().trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de mantenimiento es obligatorio (Preventivo o Correctivo)");
        }

        Equipo equipo = equipoRepository.findByIdWithLock(request.equipoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipo no encontrado con ID: " + request.equipoId()));

        Empleado empleado = null;
        if (request.empleadoId() != null) {
            empleado = empleadoRepository.findById(request.empleadoId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Empleado no encontrado con ID: " + request.empleadoId()));
            if (empleado.getEstado() != null && empleado.getEstado() == 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El técnico asignado se encuentra inactivo");
            }
        }

        if (request.detalles() == null || request.detalles().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El mantenimiento debe tener al menos un detalle");
        }

        Mantenimiento mantenimiento = new Mantenimiento();
        mantenimiento.setFechaSolicitud(LocalDate.now());
        mantenimiento.setFechaProgramada(request.fechaProgramada());
        if (request.fechaRealizado() != null) {
            mantenimiento.setFechaRealizado(request.fechaRealizado());
            mantenimiento.setEstadoOrden(2); // Realizado
        } else {
            mantenimiento.setEstadoOrden(1); // Programado / En taller
        }
        mantenimiento.setTipo(request.tipo().trim());
        mantenimiento.setObservaciones(request.observaciones());
        mantenimiento.setEquipo(equipo);
        mantenimiento.setEmpleado(empleado);

        for (RequestMantenimiento.DetalleMantenimientoRequest detalleRequest : request.detalles()) {
            if (detalleRequest.cantidad() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La cantidad de insumos en el detalle debe ser mayor a cero");
            }

            List<Producto> productos = new ArrayList<>();
            if (detalleRequest.productoIds() != null && !detalleRequest.productoIds().isEmpty()) {
                for (Integer productoId : detalleRequest.productoIds()) {
                    if (productoId == null) {
                        throw new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "El producto con ID " + productoId + " no existe");
                    }
                    Producto prod = productoRepository.findById(productoId)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "El producto con ID " + productoId + " no existe"));

                    if (prod.getEstado() != null && prod.getEstado() == 0) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "El repuesto '" + prod.getNombre() + "' se encuentra inactivo");
                    }
                    if (prod.getStock() < detalleRequest.cantidad()) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Stock insuficiente del repuesto '" + prod.getNombre()
                                        + "' (Disponible: " + prod.getStock()
                                        + ", Requerido: " + detalleRequest.cantidad() + ")");
                    }
                    productos.add(prod);
                }
            }

            MantenimientoDetalle detalle = new MantenimientoDetalle();
            detalle.setCantidad(detalleRequest.cantidad());
            detalle.setDescripcion(detalleRequest.descripcion());
            detalle.setObservaciones(detalleRequest.observaciones());
            detalle.setProductos(productos);

            mantenimiento.agregarDetalle(detalle);
        }

        // Si es una nueva orden programada pendiente, validamos que el equipo no esté alquilado y lo pasamos a taller
        if (request.fechaRealizado() == null) {
            if (equipo.getEstado() != null && equipo.getEstado() == 2) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No se puede programar mantenimiento en taller para el equipo '" + equipo.getCodigo()
                                + "' porque se encuentra actualmente alquilado en obra.");
            }
            equipo.setEstado(3); // 3 = En mantenimiento
            equipoRepository.save(equipo);
        }

        return mantenimientoRepository.save(mantenimiento);
    }

    // =========================================================================
    // FLUJO 2: EJECUTAR / CULMINAR MANTENIMIENTO CON DESCUENTO REAL DE STOCK
    // =========================================================================
    @Transactional
    public Mantenimiento ejecutarMantenimiento(int id, RequestEjecutarMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mantenimiento no encontrado con ID: " + id));

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del informe de ejecución son obligatorios");
        }

        int estadoActual = obtenerEstadoEfectivo(mantenimiento);
        if (estadoActual == 3) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede ejecutar la orden MNT-" + id + " porque fue cancelada");
        }
        if (estadoActual == 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La orden MNT-" + id + " ya fue ejecutada anteriormente");
        }

        LocalDate fechaEjecucion = request.fechaRealizado() != null ? request.fechaRealizado() : LocalDate.now();
        if (mantenimiento.getFechaSolicitud() != null && fechaEjecucion.isBefore(mantenimiento.getFechaSolicitud())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de ejecución no puede ser anterior a la fecha de solicitud ("
                            + mantenimiento.getFechaSolicitud() + ")");
        }

        if (request.empleadoId() != null) {
            Empleado tecnico = empleadoRepository.findById(request.empleadoId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Técnico no encontrado con ID: " + request.empleadoId()));
            if (tecnico.getEstado() != null && tecnico.getEstado() == 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El técnico seleccionado se encuentra inactivo");
            }
            mantenimiento.setEmpleado(tecnico);
        }

        Equipo equipo = equipoRepository.findByIdWithLock(mantenimiento.getEquipo().getId())
                .orElse(mantenimiento.getEquipo());

        if (request.nuevoHorometro() != null) {
            if (request.nuevoHorometro() < equipo.getHorometro()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El horómetro actualizado (" + request.nuevoHorometro()
                                + " h) no puede ser menor al horómetro actual del equipo ("
                                + equipo.getHorometro() + " h)");
            }
            equipo.setHorometro(request.nuevoHorometro());
        }

        // Si se agregaron repuestos adicionales al momento de ejecutar (ej. mantenimiento correctivo autogenerado)
        if (request.productoIdsAdicionales() != null && !request.productoIdsAdicionales().isEmpty()) {
            int cantAdicional = request.cantidadAdicional() != null && request.cantidadAdicional() > 0
                    ? request.cantidadAdicional()
                    : 1;
            List<Producto> nuevosRepuestos = new ArrayList<>();
            for (Integer prodId : request.productoIdsAdicionales()) {
                if (prodId == null) {
                    continue;
                }
                Producto p = productoRepository.findByIdWithLock(prodId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Repuesto adicional no encontrado con ID: " + prodId));
                nuevosRepuestos.add(p);
            }

            if (!nuevosRepuestos.isEmpty()) {
                if (mantenimiento.getDetalles() != null && !mantenimiento.getDetalles().isEmpty()
                        && (mantenimiento.getDetalles().get(0).getProductos() == null
                                || mantenimiento.getDetalles().get(0).getProductos().isEmpty())) {
                    MantenimientoDetalle det0 = mantenimiento.getDetalles().get(0);
                    det0.setProductos(nuevosRepuestos);
                    det0.setCantidad(cantAdicional);
                } else {
                    MantenimientoDetalle nuevoDet = new MantenimientoDetalle();
                    nuevoDet.setCantidad(cantAdicional);
                    nuevoDet.setDescripcion("Repuestos adicionales instalados en ejecución técnica");
                    nuevoDet.setObservaciones(request.informeTecnico().trim());
                    nuevoDet.setProductos(nuevosRepuestos);
                    mantenimiento.agregarDetalle(nuevoDet);
                }
            }
        }

        // Consumo transaccional de stock de todos los repuestos de la orden con bloqueo pesimista
        if (mantenimiento.getDetalles() != null) {
            for (MantenimientoDetalle det : mantenimiento.getDetalles()) {
                int unidadesPorProducto = Math.max(1, det.getCantidad());
                if (det.getProductos() != null) {
                    for (Producto prod : det.getProductos()) {
                        Producto prodLock = productoRepository.findByIdWithLock(prod.getId())
                                .orElseThrow(() -> new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Repuesto no encontrado con ID: " + prod.getId()));

                        if (prodLock.getStock() < unidadesPorProducto) {
                            throw new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "Stock insuficiente para culminar el mantenimiento. El repuesto '"
                                            + prodLock.getNombre() + "' tiene stock " + prodLock.getStock()
                                            + " y la orden requiere " + unidadesPorProducto + " unidad(es).");
                        }

                        prodLock.setStock(prodLock.getStock() - unidadesPorProducto);
                        productoRepository.save(prodLock);
                    }
                }
                det.setObservaciones((det.getObservaciones() != null ? det.getObservaciones() + " | " : "")
                        + "Ejecutado: " + request.informeTecnico().trim());
            }
        }

        mantenimiento.setFechaRealizado(fechaEjecucion);
        mantenimiento.setEstadoOrden(2); // 2 = Realizado
        mantenimiento.setObservaciones((mantenimiento.getObservaciones() != null
                ? mantenimiento.getObservaciones() + " | "
                : "") + "INFORME TÉCNICO (" + fechaEjecucion + "): " + request.informeTecnico().trim());

        Mantenimiento guardado = mantenimientoRepository.save(mantenimiento);

        // Liberar el equipo a Disponible si no tiene otra orden de mantenimiento pendiente ni está alquilado
        boolean otroPendiente = mantenimientoRepository.existeMantenimientoPendienteParaEquipo(
                equipo.getId(), guardado.getId());
        if (!otroPendiente && (equipo.getEstado() == null || equipo.getEstado() == 3)) {
            equipo.setEstado(1); // 1 = Disponible
        }
        equipoRepository.save(equipo);

        return guardado;
    }

    // =========================================================================
    // FLUJO 3: REPROGRAMAR ORDEN DE MANTENIMIENTO PENDIENTE
    // =========================================================================
    @Transactional
    public Mantenimiento reprogramarMantenimiento(int id, RequestReprogramarMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mantenimiento no encontrado con ID: " + id));

        if (request == null || request.nuevaFechaProgramada() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La nueva fecha programada es obligatoria");
        }

        int estadoActual = obtenerEstadoEfectivo(mantenimiento);
        if (estadoActual != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo se pueden reprogramar órdenes de mantenimiento pendientes (Programadas)");
        }

        if (!request.nuevaFechaProgramada().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La nueva fecha programada debe ser posterior al día de hoy");
        }

        if (request.empleadoId() != null) {
            Empleado tecnico = empleadoRepository.findById(request.empleadoId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Técnico no encontrado con ID: " + request.empleadoId()));
            mantenimiento.setEmpleado(tecnico);
        }

        mantenimiento.setFechaProgramada(request.nuevaFechaProgramada());
        if (request.observaciones() != null && !request.observaciones().trim().isEmpty()) {
            mantenimiento.setObservaciones((mantenimiento.getObservaciones() != null
                    ? mantenimiento.getObservaciones() + " | "
                    : "") + "Reprogramado para " + request.nuevaFechaProgramada() + ": "
                    + request.observaciones().trim());
        }

        return mantenimientoRepository.save(mantenimiento);
    }

    // =========================================================================
    // FLUJO 4: CANCELAR ORDEN DE MANTENIMIENTO PENDIENTE Y LIBERAR EQUIPO
    // =========================================================================
    @Transactional
    public Mantenimiento cancelarMantenimiento(int id, RequestCancelarMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mantenimiento no encontrado con ID: " + id));

        if (request == null || request.motivo() == null || request.motivo().trim().length() < 5) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe especificar un motivo válido de al menos 5 caracteres para cancelar la orden");
        }

        int estadoActual = obtenerEstadoEfectivo(mantenimiento);
        if (estadoActual == 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede cancelar la orden MNT-" + id + " porque ya fue ejecutada");
        }
        if (estadoActual == 3) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La orden MNT-" + id + " ya se encuentra cancelada");
        }

        mantenimiento.setEstadoOrden(3); // 3 = Cancelado
        mantenimiento.setObservaciones((mantenimiento.getObservaciones() != null
                ? mantenimiento.getObservaciones() + " | "
                : "") + "ORDEN CANCELADA: " + request.motivo().trim());

        Mantenimiento guardado = mantenimientoRepository.save(mantenimiento);

        Equipo equipo = equipoRepository.findByIdWithLock(mantenimiento.getEquipo().getId())
                .orElse(mantenimiento.getEquipo());

        boolean otroPendiente = mantenimientoRepository.existeMantenimientoPendienteParaEquipo(
                equipo.getId(), guardado.getId());
        if (!otroPendiente && equipo.getEstado() != null && equipo.getEstado() == 3) {
            equipo.setEstado(1); // 1 = Disponible nuevamente
            equipoRepository.save(equipo);
        }

        return guardado;
    }

    @Transactional(readOnly = true)
    public Mantenimiento obtenerMantenimiento(int id) {
        return mantenimientoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mantenimiento no encontrado con ID: " + id));
    }

    @Transactional
    public Mantenimiento actualizarFechaRealizado(int id, LocalDate fechaRealizado) {
        if (fechaRealizado == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha realizada no puede ser nula");
        }

        Mantenimiento mantenimiento = mantenimientoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mantenimiento no encontrado con ID: " + id));

        mantenimiento.setFechaRealizado(fechaRealizado);
        mantenimiento.setEstadoOrden(2);

        Equipo equipo = mantenimiento.getEquipo();
        if (equipo != null && equipo.getEstado() != null && equipo.getEstado() == 3) {
            boolean otroPendiente = mantenimientoRepository.existeMantenimientoPendienteParaEquipo(
                    equipo.getId(), mantenimiento.getId());
            if (!otroPendiente) {
                equipo.setEstado(1);
                equipoRepository.save(equipo);
            }
        }

        return mantenimientoRepository.save(mantenimiento);
    }

    @Transactional(readOnly = true)
    public List<Mantenimiento> listarMantenimientos() {
        return mantenimientoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Mantenimiento> buscarMantenimientosPorTecnicoYTipo(String dni, String tipo) {
        if (dni == null || dni.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El parámetro 'dni' no puede estar vacío");
        }
        if (tipo == null || tipo.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El parámetro 'tipo' no puede estar vacío");
        }
        if (!empleadoRepository.existsByDni(dni.trim())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Técnico no encontrado con DNI: " + dni.trim());
        }

        return mantenimientoRepository.findMantenimientosPorTecnicoYTipo(dni.trim(), tipo.trim());
    }

    @Transactional(readOnly = true)
    public List<ResponseProductoConsumido> resumenProductosConsumidosPorEquipo(String codigoEquipo) {
        if (codigoEquipo == null || codigoEquipo.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El parámetro 'codigoEquipo' no puede estar vacío");
        }

        if (!equipoRepository.existsByCodigo(codigoEquipo.trim())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Equipo no encontrado con código: " + codigoEquipo.trim());
        }
        List<Object[]> resultados = mantenimientoRepository
                .resumenProductosConsumidosPorEquipo(codigoEquipo.trim());

        return resultados.stream().map(row -> new ResponseProductoConsumido(
                (String) row[0],
                (String) row[1],
                ((Number) row[2]).longValue())).toList();
    }

    public int obtenerEstadoEfectivo(Mantenimiento m) {
        if (m.getEstadoOrden() != null) {
            return m.getEstadoOrden();
        }
        return m.getFechaRealizado() != null ? 2 : 1;
    }
}
