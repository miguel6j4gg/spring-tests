package pe.edu.uls.tests_productos.cu.adminAlquiler.controller;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestActualizarAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestCancelarAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestDevolucionAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.DetalleEquiposProductosResponse;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.ResponseAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.ResponseLiquidacionAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.service.AlquilerService;
import pe.edu.uls.tests_productos.domain.entity.Alquiler;

@RestController
@RequestMapping("/alquileres")
public class AlquilerController {

    private final AlquilerService alquilerService;

    public AlquilerController(AlquilerService alquilerService) {
        this.alquilerService = alquilerService;
    }

    @PostMapping("/con-lock")
    public ResponseAlquiler registrarAlquilerConLock(@RequestBody RequestAlquiler request) {
        Alquiler alquiler = alquilerService.registrarAlquilerConLock(request);
        return alquilerService.convertirAResponse(alquiler);
    }

    @PostMapping("/sin-lock")
    public ResponseAlquiler registrarAlquilerSinLock(@RequestBody RequestAlquiler request) {
        Alquiler alquiler = alquilerService.registrarAlquilerSinLock(request);
        return alquilerService.convertirAResponse(alquiler);
    }

    // Proceso 1 - Flujo Principal: Contratar / Reservar alquiler con control de concurrencia
    @PostMapping
    public ResponseAlquiler registrarAlquiler(@RequestBody RequestAlquiler request) {
        Alquiler alquiler = alquilerService.registrarAlquiler(request);
        return alquilerService.convertirAResponse(alquiler);
    }

    // Proceso 1 - Flujo Alternativo: Cancelar / Anular contrato de alquiler vigente
    @PostMapping("/{id}/cancelar")
    public ResponseAlquiler cancelarAlquiler(
            @PathVariable int id,
            @Valid @RequestBody RequestCancelarAlquiler request) {
        Alquiler alquiler = alquilerService.cancelarAlquiler(id, request);
        return alquilerService.convertirAResponse(alquiler);
    }

    // Proceso 2 - Flujo Completo: Devolución, Inspección Técnica y Liquidación de Garantía
    @PostMapping("/{id}/devolucion")
    public ResponseLiquidacionAlquiler procesarDevolucionYLiquidacion(
            @PathVariable int id,
            @Valid @RequestBody RequestDevolucionAlquiler request) {
        return alquilerService.procesarDevolucionYLiquidacion(id, request);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseAlquiler obtenerAlquiler(@PathVariable int id) {
        Alquiler alquiler = alquilerService.obtenerAlquiler(id);
        return alquilerService.convertirAResponse(alquiler);
    }

    @RequestMapping(value = "/{id}", method = { RequestMethod.PATCH, RequestMethod.PUT })
    public ResponseAlquiler actualizarAlquiler(
            @PathVariable int id,
            @RequestBody RequestActualizarAlquiler request) {
        Alquiler alquiler = alquilerService.actualizarAlquiler(id, request);
        return alquilerService.convertirAResponse(alquiler);
    }

    @GetMapping("/por-cliente-equipo")
    @Transactional(readOnly = true)
    public List<ResponseAlquiler> buscarPorClienteYEquipo(
            @RequestParam int entidadId,
            @RequestParam int equipoId) {
        return alquilerService.buscarPorEntidadYEquipo(entidadId, equipoId)
                .stream()
                .map(alquilerService::convertirAResponse)
                .toList();
    }

    @GetMapping("/por-modelo")
    @Transactional(readOnly = true)
    public List<ResponseAlquiler> buscarPorModeloEquipo(@RequestParam String modelo) {
        return alquilerService.buscarPorModeloEquipo(modelo)
                .stream()
                .map(alquilerService::convertirAResponse)
                .toList();
    }

    @GetMapping(value = { "/{id}/detalle-equipos-productos", "/detalle-equipos-productos/{id}" })
    public DetalleEquiposProductosResponse obtenerDetalleEquiposProductos(@PathVariable int id) {
        return alquilerService.obtenerDetalleEquiposProductos(id);
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ResponseAlquiler> listarAlquileres() {
        return alquilerService.listarAlquileres()
                .stream()
                .map(alquilerService::convertirAResponse)
                .toList();
    }
}
