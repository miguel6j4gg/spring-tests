package pe.edu.uls.tests_productos.cu.adminEquipo.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record RequestEquipo(
        @NotBlank(message = "El código del equipo es obligatorio")
        @Pattern(regexp = "^[A-Za-z0-9-]{3,30}$", message = "El código debe tener entre 3 y 30 caracteres alfanuméricos o guiones")
        String codigo,

        @NotBlank(message = "El nombre del equipo es obligatorio")
        @Size(min = 3, max = 100, message = "El nombre del equipo debe tener entre 3 y 100 caracteres")
        String nombre,

        @NotBlank(message = "El modelo del equipo es obligatorio")
        @Size(min = 2, max = 80, message = "El modelo debe tener entre 2 y 80 caracteres")
        String modelo,

        @Positive(message = "La potencia nominal (kW) debe ser mayor a cero")
        double potencia,

        @PositiveOrZero(message = "El horómetro no puede ser negativo")
        double horometro,

        @NotBlank(message = "La ubicación o sede operativa es obligatoria")
        @Size(min = 2, max = 80, message = "La ubicación debe tener entre 2 y 80 caracteres")
        String ubicacion,

        @NotBlank(message = "El tipo de combustible es obligatorio")
        String combustible,

        @NotNull(message = "El estado operativo es obligatorio")
        @Min(value = 0, message = "Estado operativo inválido")
        @Max(value = 3, message = "Estado operativo inválido")
        Integer estado) {
}
