package pe.edu.uls.tests_productos.cu.adminMantenimiento.controller;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestActualizarFechaRealizado;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestCancelarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestEjecutarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestReprogramarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.response.ResponseMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.response.ResponseProductoConsumido;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.service.MantenimientoService;
import pe.edu.uls.tests_productos.cu.adminProducto.response.ResponseProducto;
import pe.edu.uls.tests_productos.domain.entity.Mantenimiento;
import pe.edu.uls.tests_productos.domain.entity.MantenimientoDetalle;
import pe.edu.uls.tests_productos.domain.entity.Producto;

@RestController
@RequestMapping("/mantenimientos")
public class MantenimientoController {

    private final MantenimientoService mantenimientoService;

    public MantenimientoController(MantenimientoService mantenimientoService) {
        this.mantenimientoService = mantenimientoService;
    }

    // Proceso 3 - Flujo 1: Programar nueva orden de mantenimiento
    @PostMapping
    public ResponseMantenimiento registrarMantenimiento(@RequestBody RequestMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoService.registrarMantenimiento(request);
        return convertirResponse(mantenimiento);
    }

    // Proceso 3 - Flujo 2: Ejecutar mantenimiento con descuento transaccional de stock de repuestos y liberación de equipo
    @PostMapping("/{id}/ejecutar")
    public ResponseMantenimiento ejecutarMantenimiento(
            @PathVariable int id,
            @Valid @RequestBody RequestEjecutarMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoService.ejecutarMantenimiento(id, request);
        return convertirResponse(mantenimiento);
    }

    // Proceso 3 - Flujo 3: Reprogramar fecha o técnico de orden pendiente
    @PatchMapping("/{id}/reprogramar")
    public ResponseMantenimiento reprogramarMantenimiento(
            @PathVariable int id,
            @Valid @RequestBody RequestReprogramarMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoService.reprogramarMantenimiento(id, request);
        return convertirResponse(mantenimiento);
    }

    // Proceso 3 - Flujo 4: Cancelar orden pendiente y liberar equipo
    @PostMapping("/{id}/cancelar")
    public ResponseMantenimiento cancelarMantenimiento(
            @PathVariable int id,
            @Valid @RequestBody RequestCancelarMantenimiento request) {
        Mantenimiento mantenimiento = mantenimientoService.cancelarMantenimiento(id, request);
        return convertirResponse(mantenimiento);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseMantenimiento obtenerMantenimiento(@PathVariable int id) {
        Mantenimiento mantenimiento = mantenimientoService.obtenerMantenimiento(id);
        return convertirResponse(mantenimiento);
    }

    @PatchMapping("/{id}")
    public ResponseMantenimiento actualizarFechaRealizado(
            @PathVariable int id,
            @RequestBody RequestActualizarFechaRealizado request) {
        Mantenimiento mantenimiento = mantenimientoService.actualizarFechaRealizado(id, request.fechaRealizado());
        return convertirResponse(mantenimiento);
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ResponseMantenimiento> listarMantenimientos() {
        return mantenimientoService.listarMantenimientos()
                .stream()
                .map(this::convertirResponse)
                .toList();
    }

    @GetMapping("/por-tecnico")
    @Transactional(readOnly = true)
    public List<ResponseMantenimiento> buscarMantenimientosPorTecnicoYTipo(
            @RequestParam String dni,
            @RequestParam String tipo) {
        return mantenimientoService.buscarMantenimientosPorTecnicoYTipo(dni, tipo)
                .stream()
                .map(this::convertirResponse)
                .toList();
    }

    @GetMapping("/resumen-productos/{codigoEquipo}")
    public List<ResponseProductoConsumido> resumenProductosConsumidosPorEquipo(
            @PathVariable String codigoEquipo) {
        return mantenimientoService.resumenProductosConsumidosPorEquipo(codigoEquipo);
    }

    private ResponseMantenimiento convertirResponse(Mantenimiento mantenimiento) {
        List<ResponseMantenimiento.DetalleMantenimientoResponse> detalles = mantenimiento.getDetalles() != null
                ? mantenimiento.getDetalles().stream().map(this::convertirDetalle).toList()
                : List.of();

        return new ResponseMantenimiento(
                mantenimiento.getId(),
                mantenimiento.getFechaSolicitud(),
                mantenimiento.getFechaProgramada(),
                mantenimiento.getFechaRealizado(),
                mantenimiento.getTipo(),
                mantenimiento.getObservaciones(),
                mantenimientoService.obtenerEstadoEfectivo(mantenimiento),
                mantenimiento.getEquipo().getId(),
                mantenimiento.getEquipo().getCodigo(),
                mantenimiento.getEmpleado() != null ? mantenimiento.getEmpleado().getId() : null,
                detalles);
    }

    private ResponseMantenimiento.DetalleMantenimientoResponse convertirDetalle(
            MantenimientoDetalle detalle) {
        List<ResponseProducto> productos = detalle.getProductos() != null
                ? detalle.getProductos().stream().map(this::convertirProducto).toList()
                : List.of();

        return new ResponseMantenimiento.DetalleMantenimientoResponse(
                detalle.getId(),
                productos,
                detalle.getCantidad(),
                detalle.getDescripcion(),
                detalle.getObservaciones());
    }

    private ResponseProducto convertirProducto(Producto producto) {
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
