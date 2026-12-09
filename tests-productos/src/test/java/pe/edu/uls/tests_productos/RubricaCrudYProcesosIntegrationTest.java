package pe.edu.uls.tests_productos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestCancelarAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.request.RequestDevolucionAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.ResponseAlquiler;
import pe.edu.uls.tests_productos.cu.adminAlquiler.response.ResponseLiquidacionAlquiler;
import pe.edu.uls.tests_productos.cu.adminEquipo.request.RequestEquipo;
import pe.edu.uls.tests_productos.cu.adminEquipo.response.ResponseEquipo;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestCancelarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestEjecutarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.request.RequestReprogramarMantenimiento;
import pe.edu.uls.tests_productos.cu.adminMantenimiento.response.ResponseMantenimiento;
import pe.edu.uls.tests_productos.cu.adminProducto.request.RequestProducto;
import pe.edu.uls.tests_productos.cu.adminProducto.response.ResponseProducto;
import pe.edu.uls.tests_productos.domain.entity.Cliente;
import pe.edu.uls.tests_productos.domain.entity.Empleado;
import pe.edu.uls.tests_productos.domain.repository.ClienteRepository;
import pe.edu.uls.tests_productos.domain.repository.EmpleadoRepository;
import pe.edu.uls.tests_productos.domain.repository.MantenimientoRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class RubricaCrudYProcesosIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private MantenimientoRepository mantenimientoRepository;

    @Test
    @DisplayName("CRUD 1 COMPLETO (Equipos): Registrar, Consultar por ID, Actualizar, Validar errores y Eliminar")
    void testCrudCompletoEquipos() {
        String sufijo = String.valueOf(System.currentTimeMillis() % 100000);
        String codigo = "GE-CRUD-" + sufijo;

        // 1. Validación de entrada inválida (potencia <= 0 -> 400 BAD_REQUEST)
        RequestEquipo invalido = new RequestEquipo(codigo, "Equipo Inválido", "CAT-X", -50.0, 0.0, "Lima", "Diesel", 1);
        ResponseEntity<String> resInvalido = restTemplate.postForEntity("/equipos", invalido, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, resInvalido.getStatusCode());

        // 2. Registrar (POST)
        RequestEquipo crear = new RequestEquipo(codigo, "Generador Prueba CRUD", "Cummins QSX15", 450.0, 100.0, "Lima", "Diesel", 1);
        ResponseEntity<ResponseEquipo> resCrear = restTemplate.postForEntity("/equipos", crear, ResponseEquipo.class);
        assertEquals(HttpStatus.OK, resCrear.getStatusCode());
        assertNotNull(resCrear.getBody());
        int idCreado = resCrear.getBody().id();

        // 3. Código duplicado -> 409 CONFLICT
        ResponseEntity<String> resDuplicado = restTemplate.postForEntity("/equipos", crear, String.class);
        assertEquals(HttpStatus.CONFLICT, resDuplicado.getStatusCode());

        // 4. Consultar por ID (GET /{id})
        ResponseEntity<ResponseEquipo> resGet = restTemplate.getForEntity("/equipos/" + idCreado, ResponseEquipo.class);
        assertEquals(HttpStatus.OK, resGet.getStatusCode());
        assertEquals(codigo, resGet.getBody().codigo());

        // 5. Actualizar (PUT /{id})
        RequestEquipo actualizar = new RequestEquipo(codigo, "Generador Actualizado", "Cummins QSX15-PRO", 500.0, 125.0, "Arequipa", "Diesel", 1);
        ResponseEntity<ResponseEquipo> resPut = restTemplate.exchange(
                "/equipos/" + idCreado, HttpMethod.PUT, new HttpEntity<>(actualizar), ResponseEquipo.class);
        assertEquals(HttpStatus.OK, resPut.getStatusCode());
        assertEquals("Generador Actualizado", resPut.getBody().nombre());
        assertEquals("Arequipa", resPut.getBody().ubicacion());

        // 6. Eliminar (DELETE /{id})
        ResponseEntity<Void> resDel = restTemplate.exchange(
                "/equipos/" + idCreado, HttpMethod.DELETE, null, Void.class);
        assertEquals(HttpStatus.NO_CONTENT, resDel.getStatusCode());

        // 7. Verificar eliminación (GET /{id} -> 404)
        ResponseEntity<String> resNotFound = restTemplate.getForEntity("/equipos/" + idCreado, String.class);
        assertEquals(HttpStatus.NOT_FOUND, resNotFound.getStatusCode());
    }

    @Test
    @DisplayName("CRUD 2 COMPLETO (Productos): Registrar, Consultar por ID, Actualizar, Validar errores y Eliminar")
    void testCrudCompletoProductos() {
        String sufijo = String.valueOf(System.currentTimeMillis() % 100000);
        String codigo = "PRD-CRUD-" + sufijo;

        // 1. Validación de entrada inválida (precio <= 0 -> 400 BAD_REQUEST)
        RequestProducto invalido = new RequestProducto(codigo, "Filtro Inválido", "Desc", "Filtros", 0.0, 10, 1);
        ResponseEntity<String> resInvalido = restTemplate.postForEntity("/productos", invalido, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, resInvalido.getStatusCode());

        // 2. Registrar (POST)
        RequestProducto crear = new RequestProducto(codigo, "Filtro Separador Agua", "Separador Fleetguard", "Filtros", 85.0, 15, 1);
        ResponseEntity<ResponseProducto> resCrear = restTemplate.postForEntity("/productos", crear, ResponseProducto.class);
        assertEquals(HttpStatus.OK, resCrear.getStatusCode());
        assertNotNull(resCrear.getBody());
        int idCreado = resCrear.getBody().id();

        // 3. Consultar por ID (GET /{id})
        ResponseEntity<ResponseProducto> resGet = restTemplate.getForEntity("/productos/" + idCreado, ResponseProducto.class);
        assertEquals(HttpStatus.OK, resGet.getStatusCode());
        assertEquals(15, resGet.getBody().stock());

        // 4. Actualizar (PUT /{id})
        RequestProducto actualizar = new RequestProducto(codigo, "Filtro Separador Heavy Duty", "Actualizado", "Filtros", 95.0, 25, 1);
        ResponseEntity<ResponseProducto> resPut = restTemplate.exchange(
                "/productos/" + idCreado, HttpMethod.PUT, new HttpEntity<>(actualizar), ResponseProducto.class);
        assertEquals(HttpStatus.OK, resPut.getStatusCode());
        assertEquals(25, resPut.getBody().stock());
        assertEquals(95.0, resPut.getBody().precio());

        // 5. Eliminar (DELETE /{id})
        ResponseEntity<Void> resDel = restTemplate.exchange(
                "/productos/" + idCreado, HttpMethod.DELETE, null, Void.class);
        assertEquals(HttpStatus.NO_CONTENT, resDel.getStatusCode());

        // 6. Verificar 404 tras eliminar
        ResponseEntity<String> resNotFound = restTemplate.getForEntity("/productos/" + idCreado, String.class);
        assertEquals(HttpStatus.NOT_FOUND, resNotFound.getStatusCode());
    }

    @Test
    @DisplayName("PROCESOS 1, 2 y 3 INTEGRADOS: Alquiler, Cancelación, Devolución con Falla -> Mantenimiento Correctivo y Ejecución")
    void testFlujosCompletosTresProcesosDeNegocio() {
        String sufijo = String.valueOf(System.currentTimeMillis() % 100000);
        Cliente cliente = clienteRepository.findAll().stream()
                .filter(c -> c.getEntidad() != null)
                .findFirst().orElseThrow();
        Empleado tecnico = empleadoRepository.findAll().stream().findFirst().orElseThrow();

        // Crear equipo y productos limpios para el flujo completo
        ResponseEquipo equipo = restTemplate.postForEntity("/equipos",
                new RequestEquipo("GE-FLW-" + sufijo, "Generador Flujo Integral", "CAT-C9", 300.0, 200.0, "Lima", "Diesel", 1),
                ResponseEquipo.class).getBody();
        assertNotNull(equipo);

        ResponseProducto accesorio = restTemplate.postForEntity("/productos",
                new RequestProducto("ACAL-FLW-" + sufijo, "Tablero Transferencia Test", "ATS 250A", "Tableros ATS", "ACCESORIO", 400.0, 5, 1),
                ResponseProducto.class).getBody();
        assertNotNull(accesorio);

        ResponseProducto repuesto = restTemplate.postForEntity("/productos",
                new RequestProducto("PDM-FLW-" + sufijo, "Inyector Electrónico C9", "Repuesto original", "Repuestos", "MANTENIMIENTO", 320.0, 4, 1),
                ResponseProducto.class).getBody();
        assertNotNull(repuesto);

        // =====================================================================
        // PROCESO 1A: Contratar Alquiler y Cancelarlo (verifica reserva y reposición de stock)
        // =====================================================================
        RequestAlquiler reqAlq1 = crearRequestAlquiler(cliente.getEntidad().getId(), equipo.id(), accesorio.id(), 200.0);
        ResponseEntity<ResponseAlquiler> resAlq1 = restTemplate.postForEntity("/alquileres", reqAlq1, ResponseAlquiler.class);
        assertEquals(HttpStatus.OK, resAlq1.getStatusCode());
        int idAlq1 = resAlq1.getBody().id();

        // Stock del accesorio debió bajar de 5 a 4 y equipo pasar a estado 2 (Alquilado)
        assertEquals(4, restTemplate.getForEntity("/productos/" + accesorio.id(), ResponseProducto.class).getBody().stock());
        assertEquals(2, restTemplate.getForEntity("/equipos/" + equipo.id(), ResponseEquipo.class).getBody().estado());

        // No debe permitir programar mantenimiento mientras el equipo está alquilado (409 CONFLICT)
        RequestMantenimiento reqMntBloqueado = new RequestMantenimiento(
                LocalDate.now(), LocalDate.now().plusDays(2), null, "Preventivo", "Intento en equipo alquilado",
                equipo.id(), tecnico.getId(),
                List.of(new RequestMantenimiento.DetalleMantenimientoRequest(List.of(repuesto.id()), 1, "Rutina", "Obs")));
        ResponseEntity<String> resMntConflict = restTemplate.postForEntity("/mantenimientos", reqMntBloqueado, String.class);
        assertEquals(HttpStatus.CONFLICT, resMntConflict.getStatusCode());

        // Cancelar contrato ALQ-1 -> libera equipo a 1 y repone stock de accesorio a 5
        ResponseEntity<ResponseAlquiler> resCancel = restTemplate.postForEntity(
                "/alquileres/" + idAlq1 + "/cancelar",
                new RequestCancelarAlquiler("Cliente postergó inicio de obra civil"),
                ResponseAlquiler.class);
        assertEquals(HttpStatus.OK, resCancel.getStatusCode());
        assertEquals(3, resCancel.getBody().estado());
        assertEquals(5, restTemplate.getForEntity("/productos/" + accesorio.id(), ResponseProducto.class).getBody().stock());
        assertEquals(1, restTemplate.getForEntity("/equipos/" + equipo.id(), ResponseEquipo.class).getBody().estado());

        // =====================================================================
        // PROCESO 2: Nuevo Alquiler -> Devolución con validación horómetro y flujo CON_FALLA
        // =====================================================================
        ResponseAlquiler alq2 = restTemplate.postForEntity("/alquileres", reqAlq1, ResponseAlquiler.class).getBody();
        assertNotNull(alq2);

        // Error esperado (400): horómetro de retorno (180) menor al de salida (200)
        RequestDevolucionAlquiler devInvalida = new RequestDevolucionAlquiler(
                LocalDateTime.now().plusDays(5), 180.0, "CONFORME", "DEVOLVER", "Lectura errónea", null);
        ResponseEntity<String> resDevInvalida = restTemplate.postForEntity(
                "/alquileres/" + alq2.id() + "/devolucion", devInvalida, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, resDevInvalida.getStatusCode());

        // Devolución CON_FALLA: ejecuta garantía, pasa equipo a estado 3 y autogenera Mantenimiento Correctivo
        RequestDevolucionAlquiler devConFalla = new RequestDevolucionAlquiler(
                LocalDateTime.now().plusDays(12), 265.0, "CON_FALLA", "EJECUTAR",
                "Falla en inyector por combustible contaminado en obra", tecnico.getId());
        ResponseEntity<ResponseLiquidacionAlquiler> resLiq = restTemplate.postForEntity(
                "/alquileres/" + alq2.id() + "/devolucion", devConFalla, ResponseLiquidacionAlquiler.class);
        assertEquals(HttpStatus.OK, resLiq.getStatusCode());
        assertNotNull(resLiq.getBody());
        assertEquals(2, resLiq.getBody().alquiler().estado());
        assertEquals(2, resLiq.getBody().alquiler().estadoGarantia()); // 2 = Ejecutada
        assertThat(resLiq.getBody().diasMora()).isGreaterThan(0);
        assertNotNull(resLiq.getBody().mantenimientoCorrectivoId());

        int idMntAuto = resLiq.getBody().mantenimientoCorrectivoId();
        assertEquals(3, restTemplate.getForEntity("/equipos/" + equipo.id(), ResponseEquipo.class).getBody().estado());

        // =====================================================================
        // PROCESO 3: Reprogramar y Ejecutar Mantenimiento Correctivo con consumo de repuesto
        // =====================================================================
        ResponseEntity<ResponseMantenimiento> resReprog = restTemplate.exchange(
                "/mantenimientos/" + idMntAuto + "/reprogramar",
                HttpMethod.PATCH,
                new HttpEntity<>(new RequestReprogramarMantenimiento(
                        LocalDate.now().plusDays(3), tecnico.getId(), "Llegada de repuesto confirmada")),
                ResponseMantenimiento.class);
        assertEquals(HttpStatus.OK, resReprog.getStatusCode());

        // Ejecutar mantenimiento consumiendo 2 unidades del repuesto (stock pasa de 4 a 2) y liberando equipo a 1
        RequestEjecutarMantenimiento reqEjec = new RequestEjecutarMantenimiento(
                LocalDate.now(), "Reemplazo de inyectores y pruebas de carga al 100% exitosas",
                267.0, tecnico.getId(), List.of(repuesto.id()), 2);
        ResponseEntity<ResponseMantenimiento> resEjec = restTemplate.postForEntity(
                "/mantenimientos/" + idMntAuto + "/ejecutar", reqEjec, ResponseMantenimiento.class);
        assertEquals(HttpStatus.OK, resEjec.getStatusCode());
        assertEquals(2, resEjec.getBody().estadoOrden());

        // Verificar descuento de stock (4 - 2 = 2), horómetro actualizado (267.0) y equipo liberado a Disponible (1)
        assertEquals(2, restTemplate.getForEntity("/productos/" + repuesto.id(), ResponseProducto.class).getBody().stock());
        ResponseEquipo equipoFinal = restTemplate.getForEntity("/equipos/" + equipo.id(), ResponseEquipo.class).getBody();
        assertEquals(1, equipoFinal.estado());
        assertEquals(267.0, equipoFinal.horometro());

        // Programar una nueva orden y cancelarla -> estadoOrden = 3, stock intacto en 2, equipo libre en 1
        ResponseMantenimiento mntCancelable = restTemplate.postForEntity("/mantenimientos",
                new RequestMantenimiento(LocalDate.now(), LocalDate.now().plusDays(5), null, "Preventivo",
                        "Orden de prueba cancelación", equipo.id(), tecnico.getId(),
                        List.of(new RequestMantenimiento.DetalleMantenimientoRequest(List.of(repuesto.id()), 1, "Chequeo", "Obs"))),
                ResponseMantenimiento.class).getBody();
        assertNotNull(mntCancelable);
        assertEquals(3, restTemplate.getForEntity("/equipos/" + equipo.id(), ResponseEquipo.class).getBody().estado());

        ResponseEntity<ResponseMantenimiento> resCancelMnt = restTemplate.postForEntity(
                "/mantenimientos/" + mntCancelable.id() + "/cancelar",
                new RequestCancelarMantenimiento("Se reprogramará para el próximo trimestre operativo"),
                ResponseMantenimiento.class);
        assertEquals(HttpStatus.OK, resCancelMnt.getStatusCode());
        assertEquals(3, resCancelMnt.getBody().estadoOrden());
        assertEquals(2, restTemplate.getForEntity("/productos/" + repuesto.id(), ResponseProducto.class).getBody().stock());
        assertEquals(1, restTemplate.getForEntity("/equipos/" + equipo.id(), ResponseEquipo.class).getBody().estado());

        // Dejar los registros temporales de prueba como inactivos (0) para no aparecer en los selectores operativos de UI
        restTemplate.exchange("/equipos/" + equipo.id(), HttpMethod.PUT,
                new HttpEntity<>(new RequestEquipo(equipo.codigo(), equipo.nombre(), equipo.modelo(),
                        equipo.potencia(), 267.0, equipo.ubicacion(), equipo.combustible(), 0)),
                ResponseEquipo.class);
        restTemplate.exchange("/productos/" + accesorio.id(), HttpMethod.PUT,
                new HttpEntity<>(new RequestProducto(accesorio.codigo(), accesorio.nombre(), accesorio.descripcion(),
                        accesorio.categoria(), "ACCESORIO", accesorio.precio(), 5, 0)),
                ResponseProducto.class);
        restTemplate.exchange("/productos/" + repuesto.id(), HttpMethod.PUT,
                new HttpEntity<>(new RequestProducto(repuesto.codigo(), repuesto.nombre(), repuesto.descripcion(),
                        repuesto.categoria(), "MANTENIMIENTO", repuesto.precio(), 2, 0)),
                ResponseProducto.class);
    }

    private RequestAlquiler crearRequestAlquiler(int entidadId, int equipoId, int accesorioId, double horometroSalida) {
        RequestAlquiler.DetalleAlquilerRequest.ProductoAlquilerRequest prodItem =
                new RequestAlquiler.DetalleAlquilerRequest.ProductoAlquilerRequest(accesorioId, 400.0);

        RequestAlquiler.DetalleAlquilerRequest detalle = new RequestAlquiler.DetalleAlquilerRequest(
                equipoId,
                List.of(accesorioId),
                List.of(prodItem),
                1,
                1500.0,
                horometroSalida,
                0.0,
                "Planta Industrial Callao",
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(10),
                null,
                "Despacho con protocolo completo");

        return new RequestAlquiler(
                LocalDate.now(),
                LocalDate.now().plusDays(10),
                1,
                entidadId,
                2500.0,
                "carta_fianza",
                0,
                null,
                "Garantía en custodia",
                List.of(detalle));
    }
}
