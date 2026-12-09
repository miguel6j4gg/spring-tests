package pe.edu.uls.tests_productos.cu.adminProducto.response;

public record ResponseProducto(
        int id,
        String codigo,
        String nombre,
        String descripcion,
        String categoria,
        String tipoUso,
        double precio,
        int stock,
        Integer estado) {
}
