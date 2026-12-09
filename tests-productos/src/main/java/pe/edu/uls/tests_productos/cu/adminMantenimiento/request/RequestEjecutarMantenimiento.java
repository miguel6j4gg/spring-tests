package pe.edu.uls.tests_productos.cu.adminMantenimiento.request;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record RequestEjecutarMantenimiento(
        LocalDate fechaRealizado,

        @NotBlank(message = "El informe técnico de ejecución es obligatorio")
        @Size(min = 5, max = 300, message = "El informe técnico debe tener entre 5 y 300 caracteres")
        String informeTecnico,

        @PositiveOrZero(message = "El horómetro actualizado no puede ser negativo")
        Double nuevoHorometro,

        Integer empleadoId,

        List<Integer> productoIdsAdicionales,

        Integer cantidadAdicional) {
}
