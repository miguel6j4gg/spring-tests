package pe.edu.uls.tests_productos.cu.adminMantenimiento.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestCancelarMantenimiento(
        @NotBlank(message = "Debe especificar el motivo de cancelación de la orden")
        @Size(min = 5, max = 250, message = "El motivo de cancelación debe tener entre 5 y 250 caracteres")
        String motivo) {
}
