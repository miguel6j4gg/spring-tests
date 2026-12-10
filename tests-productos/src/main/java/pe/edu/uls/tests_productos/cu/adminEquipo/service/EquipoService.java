package pe.edu.uls.tests_productos.cu.adminEquipo.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.uls.tests_productos.domain.entity.Equipo;
import pe.edu.uls.tests_productos.domain.repository.AlquilerDetalleRepository;
import pe.edu.uls.tests_productos.domain.repository.AlquilerRepository;
import pe.edu.uls.tests_productos.domain.repository.EquipoRepository;
import pe.edu.uls.tests_productos.domain.repository.MantenimientoRepository;

@Service
public class EquipoService {

    private final EquipoRepository repoEquipo;
    private final AlquilerRepository alquilerRepository;
    private final AlquilerDetalleRepository alquilerDetalleRepository;
    private final MantenimientoRepository mantenimientoRepository;

    public EquipoService(
            EquipoRepository repoEquipo,
            AlquilerRepository alquilerRepository,
            AlquilerDetalleRepository alquilerDetalleRepository,
            MantenimientoRepository mantenimientoRepository) {
        this.repoEquipo = repoEquipo;
        this.alquilerRepository = alquilerRepository;
        this.alquilerDetalleRepository = alquilerDetalleRepository;
        this.mantenimientoRepository = mantenimientoRepository;
    }

    @Transactional
    public Equipo registrarEquipo(Equipo equipo) {
        normalizarYValidar(equipo);

        // Todo equipo nuevo ingresa como Disponible (1), sin excepción.
        equipo.setEstado(1);

        if (repoEquipo.existsByCodigoIgnoreCase(equipo.getCodigo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un equipo registrado con el código: " + equipo.getCodigo());
        }

        return repoEquipo.save(equipo);
    }

    @Transactional(readOnly = true)
    public Equipo obtenerEquipo(int id) {
        return repoEquipo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipo no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Equipo> buscarPorUbicacion(String ubicacion) {
        if (ubicacion == null || ubicacion.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La ubicación de búsqueda no puede estar vacía");
        }
        return repoEquipo.findByUbicacionIgnoreCase(ubicacion.trim());
    }

    @Transactional(readOnly = true)
    public List<Equipo> listarEquipos() {
        return repoEquipo.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id"));
    }

    @Transactional
    public Equipo actualizarEquipo(int id, Equipo datosActualizados) {
        Equipo existente = obtenerEquipo(id);
        normalizarYValidar(datosActualizados);

        if (repoEquipo.existsByCodigoIgnoreCaseAndIdNot(datosActualizados.getCodigo(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otro equipo registrado con el código: " + datosActualizados.getCodigo());
        }

        boolean tieneAlquilerVigente = alquilerRepository.existeAlquilerVigenteParaEquipo(id);
        if (tieneAlquilerVigente && datosActualizados.getEstado() != null && datosActualizados.getEstado() != 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede cambiar manualmente el estado del equipo '" + existente.getCodigo()
                            + "' porque posee un contrato de alquiler vigente. Procese primero la devolución.");
        }

        existente.setCodigo(datosActualizados.getCodigo());
        existente.setNombre(datosActualizados.getNombre());
        existente.setModelo(datosActualizados.getModelo());
        existente.setPotencia(datosActualizados.getPotencia());
        existente.setHorometro(datosActualizados.getHorometro());
        existente.setUbicacion(datosActualizados.getUbicacion());
        existente.setCombustible(datosActualizados.getCombustible());
        existente.setEstado(datosActualizados.getEstado());

        return repoEquipo.save(existente);
    }

    @Transactional
    public void eliminarEquipo(int id) {
        Equipo existente = obtenerEquipo(id);

        if (existente.getEstado() != null && existente.getEstado() == 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el equipo '" + existente.getCodigo()
                            + "' porque se encuentra actualmente alquilado.");
        }

        long usosAlquiler = alquilerDetalleRepository.countByEquipoId(id);
        long usosMantenimiento = mantenimientoRepository.countByEquipoId(id);

        if (usosAlquiler > 0 || usosMantenimiento > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el equipo '" + existente.getCodigo()
                            + "' porque registra historial operativo (" + usosAlquiler
                            + " alquiler(es) y " + usosMantenimiento
                            + " mantenimiento(s)). Puede actualizar su estado a Inactivo.");
        }

        repoEquipo.delete(existente);
    }

    private void normalizarYValidar(Equipo equipo) {
        if (equipo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del equipo son obligatorios");
        }
        if (equipo.getCodigo() == null || equipo.getCodigo().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código del equipo es obligatorio");
        }
        if (equipo.getNombre() == null || equipo.getNombre().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del equipo es obligatorio");
        }
        if (equipo.getPotencia() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La potencia del equipo debe ser mayor a cero");
        }
        if (equipo.getHorometro() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horómetro no puede ser negativo");
        }

        equipo.setCodigo(equipo.getCodigo().trim().toUpperCase());
        equipo.setNombre(equipo.getNombre().trim());
        equipo.setModelo(equipo.getModelo() != null ? equipo.getModelo().trim() : "");
        equipo.setUbicacion(equipo.getUbicacion() != null ? equipo.getUbicacion().trim() : "");
        equipo.setCombustible(equipo.getCombustible() != null ? equipo.getCombustible().trim() : "Diesel");
        if (equipo.getEstado() == null) {
            equipo.setEstado(1);
        }
    }
}
