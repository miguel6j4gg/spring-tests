package pe.edu.uls.tests_productos.cu.adminMantenimiento.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestReprogramarMantenimiento(
        @NotNull(message = "La nueva fecha programada es obligatoria")
        LocalDate nuevaFechaProgramada,

        Integer empleadoId,

        @Size(max = 300, message = "Las observaciones no deben superar los 300 caracteres")
        String observaciones) {
}
