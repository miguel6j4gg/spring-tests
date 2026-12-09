package pe.edu.uls.tests_productos.cu.adminAlquiler.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestCancelarAlquiler(
        @NotBlank(message = "Debe especificar el motivo de cancelación del contrato")
        @Size(min = 5, max = 250, message = "El motivo de cancelación debe tener entre 5 y 250 caracteres")
        String motivo) {
}
