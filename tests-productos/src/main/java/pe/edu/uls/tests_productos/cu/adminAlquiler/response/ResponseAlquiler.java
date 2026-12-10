package pe.edu.uls.tests_productos.cu.adminAlquiler.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import pe.edu.uls.tests_productos.cu.adminProducto.response.ResponseProducto;

public record ResponseAlquiler(
        int id,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Integer estado,
        int entidadId,
        String entidadCorreo,
        // Garantía
        double montoGarantia,
        String tipoGarantia,
        Integer estadoGarantia,
        LocalDate fechaDevolucionGarantia,
        String observacionesGarantia,
        List<DetalleAlquilerResponse> detalles

) {

    public record DetalleAlquilerResponse(
            int id,
            int equipoId,
            String codigoEquipo,
            String nombreEquipo,
            List<ProductoAlquiladoResponse> productos,
            int cantidad,
            double precioUnitario,
            double horometroSalida,
            double horometroRetorno,
            LocalDateTime fechaSalida,
            LocalDateTime fechaRetornoEstimada,
            LocalDateTime fechaRetorno,
            String lugar,
            String observaciones) {

        public record ProductoAlquiladoResponse(
                ResponseProducto producto,
                double precio,
                int cantidad) {
        }
    }
}