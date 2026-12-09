package pe.edu.uls.tests_productos.cu.adminAlquiler.response;

public record ResponseLiquidacionAlquiler(
        ResponseAlquiler alquiler,
        long diasPactados,
        long diasReales,
        long diasMora,
        double horasOperadas,
        double subtotalEquipos,
        double subtotalAccesorios,
        double recargoMora,
        double montoGarantiaOriginal,
        double montoGarantiaDevuelto,
        double montoGarantiaEjecutado,
        double totalLiquidado,
        String condicionEquipo,
        String resultadoOperativo,
        Integer mantenimientoCorrectivoId) {
}
