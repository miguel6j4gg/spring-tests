package pe.edu.uls.tests_productos.cu.adminProducto.controller;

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
import pe.edu.uls.tests_productos.cu.adminProducto.mapper.ProductoMapper;
import pe.edu.uls.tests_productos.cu.adminProducto.request.RequestProducto;
import pe.edu.uls.tests_productos.cu.adminProducto.response.ResponseProducto;
import pe.edu.uls.tests_productos.cu.adminProducto.service.ProductoService;
import pe.edu.uls.tests_productos.domain.entity.Producto;

@RestController
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final ProductoMapper productoMapper;

    public ProductoController(ProductoService productoService, ProductoMapper productoMapper) {
        this.productoService = productoService;
        this.productoMapper = productoMapper;
    }

    @PostMapping
    public ResponseProducto registrarProducto(@Valid @RequestBody RequestProducto request) {
        Producto producto = productoMapper.toProducto(request);
        producto = productoService.registrarProducto(producto);
        return productoMapper.toResponse(producto);
    }

    @GetMapping("/{id}")
    public ResponseProducto obtenerProducto(@PathVariable int id) {
        Producto producto = productoService.obtenerProducto(id);
        return productoMapper.toResponse(producto);
    }

    @GetMapping("/categoria/{categoria}")
    public List<ResponseProducto> buscarPorCategoria(@PathVariable String categoria) {
        return productoService.buscarPorCategoria(categoria)
                .stream()
                .map(productoMapper::toResponse)
                .toList();
    }

    @GetMapping("/tipo/{tipoUso}")
    public List<ResponseProducto> buscarPorTipoUso(@PathVariable String tipoUso) {
        return productoService.buscarPorTipoUso(tipoUso)
                .stream()
                .map(productoMapper::toResponse)
                .toList();
    }

    @GetMapping
    public List<ResponseProducto> listarProductos() {
        return productoService.listarProductos()
                .stream()
                .map(productoMapper::toResponse)
                .toList();
    }

    @PutMapping("/{id}")
    public ResponseProducto actualizarProducto(
            @PathVariable int id,
            @Valid @RequestBody RequestProducto request) {
        Producto datos = productoMapper.toProducto(request);
        Producto actualizado = productoService.actualizarProducto(id, datos);
        return productoMapper.toResponse(actualizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable int id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }
}
