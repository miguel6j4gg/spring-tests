package pe.edu.uls.tests_productos.cu.adminEquipo.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.edu.uls.tests_productos.cu.adminEquipo.mapper.EquipoMapper;
import pe.edu.uls.tests_productos.cu.adminEquipo.request.RequestEquipo;
import pe.edu.uls.tests_productos.cu.adminEquipo.response.ResponseEquipo;
import pe.edu.uls.tests_productos.cu.adminEquipo.service.EquipoService;
import pe.edu.uls.tests_productos.domain.entity.Equipo;

@RestController
@RequestMapping("/equipos")
public class EquipoController {

    private final EquipoService equipoService;
    private final EquipoMapper equipoMapper;

    public EquipoController(EquipoService equipoService, EquipoMapper equipoMapper) {
        this.equipoService = equipoService;
        this.equipoMapper = equipoMapper;
    }

    @PostMapping
    public ResponseEquipo registrarEquipo(@Valid @RequestBody RequestEquipo request) {
        Equipo equipo = equipoMapper.toEquipo(request);
        equipo = equipoService.registrarEquipo(equipo);
        return equipoMapper.toResponse(equipo);
    }

    @GetMapping("/{id}")
    public ResponseEquipo obtenerEquipo(@PathVariable int id) {
        Equipo equipo = equipoService.obtenerEquipo(id);
        return equipoMapper.toResponse(equipo);
    }

    @GetMapping("/ubicacion/{ubicacion}")
    public List<ResponseEquipo> buscarPorUbicacion(@PathVariable String ubicacion) {
        return equipoService.buscarPorUbicacion(ubicacion)
                .stream()
                .map(equipoMapper::toResponse)
                .toList();
    }

    @GetMapping
    public List<ResponseEquipo> listarEquipos() {
        return equipoService.listarEquipos()
                .stream()
                .map(equipoMapper::toResponse)
                .toList();
    }

    @PutMapping("/{id}")
    public ResponseEquipo actualizarEquipo(
            @PathVariable int id,
            @Valid @RequestBody RequestEquipo request) {
        Equipo datos = equipoMapper.toEquipo(request);
        Equipo actualizado = equipoService.actualizarEquipo(id, datos);
        return equipoMapper.toResponse(actualizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarEquipo(@PathVariable int id) {
        equipoService.eliminarEquipo(id);
        return ResponseEntity.noContent().build();
    }
}
