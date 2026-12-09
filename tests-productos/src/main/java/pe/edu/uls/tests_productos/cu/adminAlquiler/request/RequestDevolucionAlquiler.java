package pe.edu.uls.tests_productos.cu.adminAlquiler.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record RequestDevolucionAlquiler(
        @NotNull(message = "La fecha y hora real de retorno es obligatoria")
        LocalDateTime fechaRetorno,

        @NotNull(message = "El horómetro de retorno es obligatorio")
        @PositiveOrZero(message = "El horómetro de retorno no puede ser negativo")
        Double horometroRetorno,

        @NotBlank(message = "La condición técnica del equipo es obligatoria (CONFORME o CON_FALLA)")
        String condicionEquipo,

        @NotBlank(message = "La decisión sobre la garantía es obligatoria (DEVOLVER o EJECUTAR)")
        String decisionGarantia,

        @NotBlank(message = "Las observaciones de inspección técnica son obligatorias")
        @Size(min = 5, max = 300, message = "Las observaciones de inspección deben tener entre 5 y 300 caracteres")
        String observacionesInspeccion,

        Integer empleadoInspectorId) {
}
