package pe.edu.uls.tests_productos.cu.adminProducto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record RequestProducto(
        @NotBlank(message = "El código es obligatorio (ej. PDM000001 o ACAL000001)")
        @Pattern(regexp = "^[A-Za-z0-9-]{3,30}$", message = "El código debe tener entre 3 y 30 caracteres alfanuméricos o guiones")
        String codigo,

        @NotBlank(message = "El nombre del ítem es obligatorio")
        @Size(min = 3, max = 120, message = "El nombre debe tener entre 3 y 120 caracteres")
        String nombre,

        @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
        String descripcion,

        @NotBlank(message = "La categoría es obligatoria")
        @Size(min = 2, max = 60, message = "La categoría debe tener entre 2 y 60 caracteres")
        String categoria,

        String tipoUso,

        @Positive(message = "El precio unitario debe ser mayor a cero")
        double precio,

        @PositiveOrZero(message = "El stock no puede ser negativo")
        int stock,

        @NotNull(message = "El estado es obligatorio")
        @Min(value = 0, message = "Estado inválido")
        @Max(value = 1, message = "Estado inválido")
        Integer estado) {

    public RequestProducto(
            String codigo,
            String nombre,
            String descripcion,
            String categoria,
            double precio,
            int stock,
            Integer estado) {
        this(codigo, nombre, descripcion, categoria, null, precio, stock, estado);
    }
}
