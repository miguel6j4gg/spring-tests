package pe.edu.uls.tests_productos.cu.adminProducto.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.uls.tests_productos.domain.entity.Producto;
import pe.edu.uls.tests_productos.domain.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository repoProducto;

    public ProductoService(ProductoRepository repoProducto) {
        this.repoProducto = repoProducto;
    }

    @Transactional
    public Producto registrarProducto(Producto producto) {
        normalizarYValidar(producto);

        if (repoProducto.existsByCodigoIgnoreCase(producto.getCodigo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un registro con el código: " + producto.getCodigo());
        }

        return repoProducto.save(producto);
    }

    @Transactional(readOnly = true)
    public Producto obtenerProducto(int id) {
        return repoProducto.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<Producto> buscarPorCategoria(String categoria) {
        if (categoria == null || categoria.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La categoría de búsqueda no puede estar vacía");
        }
        return repoProducto.findByCategoriaIgnoreCase(categoria.trim());
    }

    @Transactional(readOnly = true)
    public List<Producto> buscarPorTipoUso(String tipoUso) {
        if (tipoUso == null || tipoUso.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de uso no puede estar vacío (MANTENIMIENTO o ACCESORIO)");
        }
        String normalizado = Producto.resolverTipoUso(tipoUso, null, null);
        if (!Producto.TIPO_MANTENIMIENTO.equals(normalizado)
                && !Producto.TIPO_ACCESORIO.equals(normalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de uso inválido. Valores permitidos: MANTENIMIENTO (PDM) o ACCESORIO (ACAL)");
        }
        return repoProducto.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .filter(p -> normalizado.equalsIgnoreCase(p.getTipoUso()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductos() {
        return repoProducto.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional
    public Producto actualizarProducto(int id, Producto datosActualizados) {
        Producto existente = obtenerProducto(id);
        normalizarYValidar(datosActualizados);

        if (repoProducto.existsByCodigoIgnoreCaseAndIdNot(datosActualizados.getCodigo(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otro registro con el código: " + datosActualizados.getCodigo());
        }

        existente.setCodigo(datosActualizados.getCodigo());
        existente.setNombre(datosActualizados.getNombre());
        existente.setDescripcion(datosActualizados.getDescripcion());
        existente.setCategoria(datosActualizados.getCategoria());
        existente.setTipoUso(datosActualizados.getTipoUso());
        existente.setPrecio(datosActualizados.getPrecio());
        existente.setStock(datosActualizados.getStock());
        existente.setEstado(datosActualizados.getEstado());

        return repoProducto.save(existente);
    }

    @Transactional
    public void eliminarProducto(int id) {
        Producto existente = obtenerProducto(id);

        long usosAlquiler = repoProducto.contarUsosEnAlquileres(id);
        long usosMantenimiento = repoProducto.contarUsosEnMantenimientos(id);

        if (usosAlquiler > 0 || usosMantenimiento > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar '" + existente.getCodigo()
                            + "' porque se encuentra vinculado a operaciones registradas (" + usosAlquiler
                            + " alquiler(es) y " + usosMantenimiento
                            + " mantenimiento(s)). Puede cambiar su estado a Inactivo.");
        }

        repoProducto.delete(existente);
    }

    private void normalizarYValidar(Producto producto) {
        if (producto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del producto son obligatorios");
        }
        if (producto.getCodigo() == null || producto.getCodigo().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código del producto es obligatorio");
        }
        if (producto.getNombre() == null || producto.getNombre().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del producto es obligatorio");
        }
        if (producto.getPrecio() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio unitario debe ser mayor a cero");
        }
        if (producto.getStock() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }

        String codigoLimpio = producto.getCodigo().trim().toUpperCase();
        String categoriaLimpia = producto.getCategoria() != null ? producto.getCategoria().trim() : "General";
        String tipoResuelto = Producto.resolverTipoUso(producto.getTipoUso(), codigoLimpio, categoriaLimpia);

        if (!Producto.TIPO_MANTENIMIENTO.equals(tipoResuelto)
                && !Producto.TIPO_ACCESORIO.equals(tipoResuelto)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Clasificación inválida: debe ser MANTENIMIENTO (PDM) o ACCESORIO (ACAL)");
        }

        producto.setCodigo(codigoLimpio);
        producto.setNombre(producto.getNombre().trim());
        producto.setDescripcion(producto.getDescripcion() != null ? producto.getDescripcion().trim() : "");
        producto.setCategoria(categoriaLimpia);
        producto.setTipoUso(tipoResuelto);
        if (producto.getEstado() == null) {
            producto.setEstado(1);
        }
    }
}
