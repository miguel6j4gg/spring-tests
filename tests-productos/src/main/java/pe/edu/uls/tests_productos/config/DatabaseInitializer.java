package pe.edu.uls.tests_productos.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.uls.tests_productos.domain.entity.Almacen;
import pe.edu.uls.tests_productos.domain.entity.Alquiler;
import pe.edu.uls.tests_productos.domain.entity.AlquilerDetalle;
import pe.edu.uls.tests_productos.domain.entity.AlquilerDetalleProducto;
import pe.edu.uls.tests_productos.domain.entity.Cliente;
import pe.edu.uls.tests_productos.domain.entity.Empleado;
import pe.edu.uls.tests_productos.domain.entity.Empresa;
import pe.edu.uls.tests_productos.domain.entity.Entidad;
import pe.edu.uls.tests_productos.domain.entity.Equipo;
import pe.edu.uls.tests_productos.domain.entity.Mantenimiento;
import pe.edu.uls.tests_productos.domain.entity.MantenimientoDetalle;
import pe.edu.uls.tests_productos.domain.entity.Producto;
import pe.edu.uls.tests_productos.domain.entity.Proveedor;
import pe.edu.uls.tests_productos.domain.repository.AlmacenRepository;
import pe.edu.uls.tests_productos.domain.repository.AlquilerRepository;
import pe.edu.uls.tests_productos.domain.repository.ClienteRepository;
import pe.edu.uls.tests_productos.domain.repository.EmpleadoRepository;
import pe.edu.uls.tests_productos.domain.repository.EmpresaRepository;
import pe.edu.uls.tests_productos.domain.repository.EquipoRepository;
import pe.edu.uls.tests_productos.domain.repository.MantenimientoRepository;
import pe.edu.uls.tests_productos.domain.repository.ProductoRepository;
import pe.edu.uls.tests_productos.domain.repository.ProveedorRepository;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final ClienteRepository clienteRepository;
    private final EmpresaRepository empresaRepository;
    private final EquipoRepository equipoRepository;
    private final ProductoRepository productoRepository;
    private final AlquilerRepository alquilerRepository;
    private final MantenimientoRepository mantenimientoRepository;
    private final ProveedorRepository proveedorRepository;
    private final AlmacenRepository almacenRepository;
    private final EmpleadoRepository empleadoRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    public DatabaseInitializer(
            ClienteRepository clienteRepository,
            EmpresaRepository empresaRepository,
            EquipoRepository equipoRepository,
            ProductoRepository productoRepository,
            AlquilerRepository alquilerRepository,
            MantenimientoRepository mantenimientoRepository,
            ProveedorRepository proveedorRepository,
            AlmacenRepository almacenRepository,
            EmpleadoRepository empleadoRepository,
            org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.clienteRepository = clienteRepository;
        this.empresaRepository = empresaRepository;
        this.equipoRepository = equipoRepository;
        this.productoRepository = productoRepository;
        this.alquilerRepository = alquilerRepository;
        this.mantenimientoRepository = mantenimientoRepository;
        this.proveedorRepository = proveedorRepository;
        this.almacenRepository = almacenRepository;
        this.empleadoRepository = empleadoRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {

        System.out.println("Inicializando/verificando datos de prueba en Neon DB...");

        // Migración de columnas de garantía en alquiler si no existen
        try {
            jdbcTemplate.execute("ALTER TABLE alquiler ADD COLUMN IF NOT EXISTS monto_garantia double precision DEFAULT 0.0");
            jdbcTemplate.execute("ALTER TABLE alquiler ADD COLUMN IF NOT EXISTS tipo_garantia varchar(255)");
            jdbcTemplate.execute("ALTER TABLE alquiler ADD COLUMN IF NOT EXISTS estado_garantia integer");
            jdbcTemplate.execute("ALTER TABLE alquiler ADD COLUMN IF NOT EXISTS fecha_devolucion_garantia date");
            jdbcTemplate.execute("ALTER TABLE alquiler ADD COLUMN IF NOT EXISTS observaciones_garantia varchar(255)");
            jdbcTemplate.execute("ALTER TABLE alquiler_detalle ADD COLUMN IF NOT EXISTS fecha_retorno_estimada timestamp");
            jdbcTemplate.execute("ALTER TABLE mantenimiento ADD COLUMN IF NOT EXISTS fecha_solicitud date");
            jdbcTemplate.execute("ALTER TABLE mantenimiento ADD COLUMN IF NOT EXISTS fecha_programada date");
            jdbcTemplate.execute("ALTER TABLE mantenimiento ADD COLUMN IF NOT EXISTS fecha_realizado date");
            jdbcTemplate.execute("ALTER TABLE mantenimiento ADD COLUMN IF NOT EXISTS empleado_id integer");
            jdbcTemplate.execute("ALTER TABLE mantenimiento ADD COLUMN IF NOT EXISTS estado_orden integer");
            jdbcTemplate.execute("ALTER TABLE mantenimiento_detalle ADD COLUMN IF NOT EXISTS observaciones varchar(1000)");
            jdbcTemplate.execute("ALTER TABLE mantenimiento ALTER COLUMN observaciones TYPE varchar(1000)");
            jdbcTemplate.execute("ALTER TABLE mantenimiento_detalle ALTER COLUMN observaciones TYPE varchar(1000)");
            jdbcTemplate.execute("ALTER TABLE mantenimiento_detalle ALTER COLUMN descripcion TYPE varchar(1000)");
            jdbcTemplate.execute("ALTER TABLE alquiler ALTER COLUMN observaciones_garantia TYPE varchar(1000)");
            jdbcTemplate.execute("ALTER TABLE alquiler_detalle ALTER COLUMN observaciones TYPE varchar(1000)");
            jdbcTemplate.execute("ALTER TABLE producto ADD COLUMN IF NOT EXISTS tipo_uso varchar(30)");
            // Desactivar artefactos temporales creados por suites de integración para no ensuciar los selectores de negocio
            jdbcTemplate.execute("UPDATE producto SET estado = 0 WHERE codigo LIKE 'ACC-FLW-%' OR codigo LIKE 'REP-FLW-%' OR codigo LIKE 'ACAL-FLW-%' OR codigo LIKE 'PDM-FLW-%' OR codigo LIKE 'PROD-TEST-%' OR codigo LIKE 'PROD-NOSTOCK-%'");
            jdbcTemplate.execute("UPDATE equipo SET estado = 0 WHERE codigo LIKE 'GE-FLW-%' OR codigo LIKE 'GE-TST-%' OR codigo LIKE 'GE-LOCK-%' OR codigo LIKE 'GE-NOLOCK-%' OR codigo LIKE 'EQ-%'");
        } catch (Exception ex) {
            System.err.println("Advertencia al sincronizar columnas DDL: " + ex.getMessage());
        }

        // 1. Proveedores
        Proveedor prov1 = proveedorRepository.findAll().stream()
                .filter(p -> "20100055441".equals(p.getRuc()))
                .findFirst().orElseGet(() -> {
                    Proveedor p = new Proveedor();
                    p.setRuc("20100055441");
                    p.setRazonSocial("Ferreyros S.A. - Caterpillar Perú");
                    p.setContacto("Carlos Ramos");
                    p.setTelefono("988776655");
                    p.setEmail("contacto@ferreyros.com.pe");
                    p.setDireccion("Av. Industrial 450, Lima");
                    p.setEstado(1);
                    return proveedorRepository.save(p);
                });

        Proveedor prov2 = proveedorRepository.findAll().stream()
                .filter(p -> "20200088992".equals(p.getRuc()))
                .findFirst().orElseGet(() -> {
                    Proveedor p = new Proveedor();
                    p.setRuc("20200088992");
                    p.setRazonSocial("Distribuidora Cummins del Perú S.A.C.");
                    p.setContacto("Mariana Silva");
                    p.setTelefono("977665544");
                    p.setEmail("ventas@cummins.pe");
                    p.setDireccion("Carretera Central Km 8.5, Ate");
                    p.setEstado(1);
                    return proveedorRepository.save(p);
                });

        Proveedor prov3 = proveedorRepository.findAll().stream()
                .filter(p -> "20300099881".equals(p.getRuc()))
                .findFirst().orElseGet(() -> {
                    Proveedor p = new Proveedor();
                    p.setRuc("20300099881");
                    p.setRazonSocial("Insumos & Filtros Industriales S.A.C.");
                    p.setContacto("Pedro Gutierrez");
                    p.setTelefono("966554433");
                    p.setEmail("operaciones@filtrosperu.com");
                    p.setDireccion("Av. Argentina 2100, Callao");
                    p.setEstado(1);
                    return proveedorRepository.save(p);
                });

        // 2. Almacenes
        Almacen alm1 = almacenRepository.findAll().stream()
                .filter(a -> "ALM-01".equals(a.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Almacen a = new Almacen();
                    a.setCodigo("ALM-01");
                    a.setNombre("Patio Central de Maquinaria Lima");
                    a.setDireccion("Av. Néstor Gambetta 1500");
                    a.setCiudad("Lima");
                    a.setCapacidad(50.0);
                    a.setEstado(1);
                    return almacenRepository.save(a);
                });

        Almacen alm2 = almacenRepository.findAll().stream()
                .filter(a -> "ALM-02".equals(a.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Almacen a = new Almacen();
                    a.setCodigo("ALM-02");
                    a.setNombre("Base Operativa Arequipa Sur");
                    a.setDireccion("Parque Industrial Río Seco Mz. B");
                    a.setCiudad("Arequipa");
                    a.setCapacidad(30.0);
                    a.setEstado(1);
                    return almacenRepository.save(a);
                });

        Almacen alm3 = almacenRepository.findAll().stream()
                .filter(a -> "ALM-03".equals(a.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Almacen a = new Almacen();
                    a.setCodigo("ALM-03");
                    a.setNombre("Sede Logística Cusco");
                    a.setDireccion("Av. Huayruropata 890");
                    a.setCiudad("Cusco");
                    a.setCapacidad(20.0);
                    a.setEstado(1);
                    return almacenRepository.save(a);
                });

        // 3. Empleados
        Empleado emp1 = empleadoRepository.findAll().stream()
                .filter(e -> "45871234".equals(e.getDni()))
                .findFirst().orElseGet(() -> {
                    Empleado e = new Empleado();
                    e.setDni("45871234");
                    e.setNombre("Carlos");
                    e.setApellido("Mendoza Rojas");
                    e.setCargo("Técnico Especialista en Motores Diésel");
                    e.setTelefono("944332211");
                    e.setEmail("cmendoza@empresa.pe");
                    e.setEstado(1);
                    return empleadoRepository.save(e);
                });

        Empleado emp2 = empleadoRepository.findAll().stream()
                .filter(e -> "48923456".equals(e.getDni()))
                .findFirst().orElseGet(() -> {
                    Empleado e = new Empleado();
                    e.setDni("48923456");
                    e.setNombre("Jorge");
                    e.setApellido("Vega Castillo");
                    e.setCargo("Técnico Electricista Industrial");
                    e.setTelefono("933221100");
                    e.setEmail("jvega@empresa.pe");
                    e.setEstado(1);
                    return empleadoRepository.save(e);
                });

        // 4. Clientes
        Cliente c1 = clienteRepository.findAll().stream()
                .filter(c -> "20100012345".equals(c.getDocumento()))
                .findFirst().orElseGet(() -> {
                    Cliente c = new Cliente();
                    c.setDocumento("20100012345");
                    c.setNombre("Constructora Graña y Montero S.A.");
                    c.setApellido("Empresa");
                    c.setEntidad(entidadCliente("987654321", "Av. Javier Prado 123", "contacto@gym.pe", 1));
                    return clienteRepository.save(c);
                });

        Cliente c2 = clienteRepository.findAll().stream()
                .filter(c -> "20543210987".equals(c.getDocumento()))
                .findFirst().orElseGet(() -> {
                    Cliente c = new Cliente();
                    c.setDocumento("20543210987");
                    c.setNombre("Mining Corp Perú S.A.C.");
                    c.setApellido("Empresa");
                    c.setEntidad(entidadCliente("954321876", "Av. Ejército 456", "operaciones@miningcorp.pe", 1));
                    return clienteRepository.save(c);
                });

        // 4b. Empresas corporativas
        empresaRepository.findAll().stream()
                .filter(emp -> "20123456789".equals(emp.getRuc()))
                .findFirst().orElseGet(() -> {
                    Empresa emp = new Empresa();
                    emp.setRuc("20123456789");
                    emp.setRazonSocial("Obras Civiles Lima S.A.C.");
                    emp.setContacto("Luis Quispe");
                    emp.setEntidad(entidadCliente("987112233", "Av. Universitaria 123, Lima", "operaciones@obrasciviles.pe", 1));
                    return empresaRepository.save(emp);
                });

        empresaRepository.findAll().stream()
                .filter(emp -> "20345678912".equals(emp.getRuc()))
                .findFirst().orElseGet(() -> {
                    Empresa emp = new Empresa();
                    emp.setRuc("20345678912");
                    emp.setRazonSocial("Agroindustrial Santa Rosa S.A.");
                    emp.setContacto("Pedro Huamán");
                    emp.setEntidad(entidadCliente("978654321", "Panamericana Sur Km 45, Ica", "planta@santarosa.pe", 1));
                    return empresaRepository.save(emp);
                });

        // 5. Equipos
        Equipo e1 = equipoRepository.findAll().stream()
                .filter(e -> "GE-001".equals(e.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Equipo e = new Equipo();
                    e.setCodigo("GE-001");
                    e.setNombre("Grupo Electrógeno 01");
                    e.setModelo("Cummins QSB");
                    e.setPotencia(300.0);
                    e.setHorometro(1250.0);
                    e.setUbicacion("Arequipa");
                    e.setCombustible("Diesel");
                    e.setEstado(1);
                    e.setAlmacen(alm2);
                    return equipoRepository.save(e);
                });

        Equipo e2 = equipoRepository.findAll().stream()
                .filter(e -> "GE-002".equals(e.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Equipo e = new Equipo();
                    e.setCodigo("GE-002");
                    e.setNombre("Grupo Electrógeno 02");
                    e.setModelo("Caterpillar C15");
                    e.setPotencia(500.0);
                    e.setHorometro(850.0);
                    e.setUbicacion("Lima");
                    e.setCombustible("Diesel");
                    e.setEstado(2);
                    e.setAlmacen(alm1);
                    return equipoRepository.save(e);
                });

        equipoRepository.findAll().stream()
                .filter(e -> "GE-003".equals(e.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Equipo e = new Equipo();
                    e.setCodigo("GE-003");
                    e.setNombre("Grupo Electrógeno 03");
                    e.setModelo("Cummins C200D5");
                    e.setPotencia(200.0);
                    e.setHorometro(420.0);
                    e.setUbicacion("Lima");
                    e.setCombustible("Diesel");
                    e.setEstado(1);
                    e.setAlmacen(alm1);
                    return equipoRepository.save(e);
                });

        Equipo e4 = equipoRepository.findAll().stream()
                .filter(e -> "GE-004".equals(e.getCodigo()))
                .findFirst().orElseGet(() -> {
                    Equipo e = new Equipo();
                    e.setCodigo("GE-004");
                    e.setNombre("Grupo Electrógeno 04");
                    e.setModelo("Perkins 1106");
                    e.setPotencia(250.0);
                    e.setHorometro(600.0);
                    e.setUbicacion("Cusco");
                    e.setCombustible("Diesel");
                    e.setEstado(3);
                    e.setAlmacen(alm3);
                    return equipoRepository.save(e);
                });

        // 6A. ACCESORIOS DE ALQUILER (Prefijo ACAL -> tipo_uso = ACCESORIO)
        Producto p1 = asegurarProductoMigrado(
                "ACAL000001", "PROD-001",
                "Cables de Fuerza Trifásicos 25m",
                "Cables de potencia vulcanizados 4x50mm con terminales industriales",
                "Cables de Potencia", Producto.TIPO_ACCESORIO, 150.0, 20, prov1);

        Producto p2 = asegurarProductoMigrado(
                "ACAL000002", "PROD-002",
                "Tablero de Transferencia Automática ATS",
                "Tablero ATS 400A para conmutación y arranque automático ante corte de red",
                "Tableros ATS", Producto.TIPO_ACCESORIO, 500.0, 10, prov2);

        Producto p3 = asegurarProductoMigrado(
                "ACAL000003", "PROD-003",
                "Tanque Auxiliar de Combustible 500L",
                "Tanque externo de diésel con electrobomba de trasvase y mangueras",
                "Tanques Auxiliares", Producto.TIPO_ACCESORIO, 350.0, 8, prov1);

        asegurarProductoMigrado(
                "ACAL000004", null,
                "Remolque Móvil Industrial de Dos Ejes",
                "Tráiler homologado con freno inercial para traslado de grupo electrógeno a obra",
                "Remolques", Producto.TIPO_ACCESORIO, 420.0, 6, prov1);

        asegurarProductoMigrado(
                "ACAL000005", null,
                "Banco de Distribución Eléctrica Portátil IP65",
                "Gabinete intemperie con tomas industriales trifásicas Mennekes 63A y 32A",
                "Tableros ATS", Producto.TIPO_ACCESORIO, 280.0, 12, prov2);

        asegurarProductoMigrado(
                "ACAL000006", null,
                "Kit de Puesta a Tierra Temporal para Obra",
                "Jabalina de cobre electrolítico con cable desnudo y conectores de bronce",
                "Accesorios", Producto.TIPO_ACCESORIO, 95.0, 15, prov2);

        // 6B. PRODUCTOS DE MANTENIMIENTO (Prefijo PDM -> tipo_uso = MANTENIMIENTO)
        Producto p4 = asegurarProductoMigrado(
                "PDM000001", "PROD-004",
                "Filtro de Aceite Heavy Duty",
                "Filtro sintético de alta eficiencia para motor diésel estacionario",
                "Filtros", Producto.TIPO_MANTENIMIENTO, 45.0, 50, prov3);

        Producto p5 = asegurarProductoMigrado(
                "PDM000002", "PROD-005",
                "Filtro de Aire Industrial Primario/Secundario",
                "Cartucho filtrante doble etapa para ambientes mineros con polvo",
                "Filtros", Producto.TIPO_MANTENIMIENTO, 60.0, 40, prov3);

        Producto p6 = asegurarProductoMigrado(
                "PDM000003", "PROD-006",
                "Kit de O-Rings y Sellos de Neopreno",
                "Juego de empaques de alta temperatura para líneas de combustible e hidráulicas",
                "Repuestos", Producto.TIPO_MANTENIMIENTO, 25.0, 100, prov3);

        asegurarProductoMigrado(
                "PDM000004", null,
                "Filtro Separador de Agua y Diésel Fleetguard",
                "Elemento separador con vaso drenable para protección de bomba de inyección",
                "Filtros", Producto.TIPO_MANTENIMIENTO, 75.0, 35, prov3);

        asegurarProductoMigrado(
                "PDM000005", null,
                "Balde de Aceite Lubricante Diésel 15W-40 (5 Gal)",
                "Lubricante multigrado API CK-4 para cambio preventivo de 250 horas",
                "Lubricantes", Producto.TIPO_MANTENIMIENTO, 135.0, 30, prov3);

        asegurarProductoMigrado(
                "PDM000006", null,
                "Kit de Correas y Tensor de Alternador",
                "Juego de fajas acanaladas reforzadas para sistema de enfriamiento y carga",
                "Repuestos", Producto.TIPO_MANTENIMIENTO, 110.0, 18, prov3);

        // Completar tipo_uso en cualquier registro previo sin clasificar
        for (Producto prodExistente : productoRepository.findAll()) {
            String resuelto = Producto.resolverTipoUso(null, prodExistente.getCodigo(), prodExistente.getCategoria());
            if (!resuelto.equals(prodExistente.getTipoUso())) {
                prodExistente.setTipoUso(resuelto);
                productoRepository.save(prodExistente);
            }
        }

        // 7. Alquileres
        if (alquilerRepository.count() == 0) {
            Alquiler a1 = new Alquiler();
            a1.setEntidad(c1.getEntidad());
            a1.setFechaInicio(LocalDate.of(2026, 8, 1));
            a1.setFechaFin(LocalDate.of(2026, 8, 30));
            a1.setEstado(1);

            AlquilerDetalle ad1 = new AlquilerDetalle();
            ad1.setEquipo(e2);
            ad1.agregarProducto(productoAlquilado(p1));
            ad1.agregarProducto(productoAlquilado(p2));
            ad1.setCantidad(1);
            ad1.setPrecioUnitario(1500.0);
            ad1.setHorometroSalida(800.0);
            ad1.setHorometroRetorno(850.0);
            ad1.setFechaSalida(LocalDateTime.of(2026, 8, 1, 8, 0));
            ad1.setFechaRetorno(LocalDateTime.of(2026, 8, 30, 18, 0));
            ad1.setLugar("Mina Las Bambas");
            ad1.setObservaciones("Entrega en buen estado, verificar horómetro al retorno");
            a1.agregarDetalle(ad1);

            alquilerRepository.save(a1);

            Alquiler a2 = new Alquiler();
            a2.setEntidad(c2.getEntidad());
            a2.setFechaInicio(LocalDate.of(2026, 9, 1));
            a2.setFechaFin(LocalDate.of(2026, 9, 25));
            a2.setEstado(2);

            AlquilerDetalle ad2 = new AlquilerDetalle();
            ad2.setEquipo(e1);
            ad2.agregarProducto(productoAlquilado(p1));
            ad2.agregarProducto(productoAlquilado(p3));
            ad2.setCantidad(1);
            ad2.setPrecioUnitario(1200.0);
            ad2.setHorometroSalida(1200.0);
            ad2.setHorometroRetorno(1250.0);
            ad2.setFechaSalida(LocalDateTime.of(2026, 9, 1, 9, 0));
            ad2.setFechaRetorno(LocalDateTime.of(2026, 9, 25, 17, 0));
            ad2.setLugar("Planta Arequipa");
            ad2.setObservaciones("Entrega en buen estado, verificar horómetro al retorno");
            a2.agregarDetalle(ad2);

            alquilerRepository.save(a2);
        }

        // 8. Mantenimientos
        if (mantenimientoRepository.count() == 0) {
            Mantenimiento m1 = new Mantenimiento();
            m1.setEquipo(e4);
            m1.setEmpleado(emp1);
            m1.setFechaSolicitud(LocalDate.of(2026, 9, 10));
            m1.setFechaProgramada(LocalDate.of(2026, 9, 14));
            m1.setFechaRealizado(LocalDate.of(2026, 9, 15));
            m1.setTipo("Preventivo");
            m1.setObservaciones("Mantenimiento rutinario con reemplazo de insumos");

            MantenimientoDetalle md1 = new MantenimientoDetalle();
            md1.setCantidad(3);
            md1.setDescripcion("Reemplazo de filtros de aceite, aire y kit de o-rings");
            md1.setObservaciones("Se realizó el mantenimiento siguiendo el protocolo estándar");
            md1.setProductos(List.of(p4, p5, p6));
            m1.agregarDetalle(md1);

            mantenimientoRepository.save(m1);

            Mantenimiento m2 = new Mantenimiento();
            m2.setEquipo(e1);
            m2.setEmpleado(emp2);
            m2.setFechaSolicitud(LocalDate.of(2026, 9, 20));
            m2.setFechaProgramada(LocalDate.of(2026, 9, 25));
            m2.setFechaRealizado(LocalDate.of(2026, 9, 26));
            m2.setTipo("Correctivo");
            m2.setObservaciones("Cambio de cableado deteriorado y filtro de aceite");

            MantenimientoDetalle md2 = new MantenimientoDetalle();
            md2.setCantidad(2);
            md2.setDescripcion("Cambio de cables trifásicos y filtro");
            md2.setObservaciones("Se reemplazaron los componentes defectuosos y se verificó el funcionamiento");
            md2.setProductos(List.of(p1, p4));
            m2.agregarDetalle(md2);

            mantenimientoRepository.save(m2);
        }

        System.out.println("Base de datos de Neon actualizada con éxito con todos los registros necesarios.");
    }

    private Producto asegurarProductoMigrado(
            String nuevoCodigo,
            String codigoAnterior,
            String nombre,
            String descripcion,
            String categoria,
            String tipoUso,
            double precio,
            int stockBase,
            Proveedor proveedor) {

        List<Producto> actuales = productoRepository.findAll();
        Producto existenteNuevo = actuales.stream()
                .filter(p -> nuevoCodigo.equalsIgnoreCase(p.getCodigo()))
                .findFirst()
                .orElse(null);

        if (existenteNuevo != null) {
            boolean cambio = false;
            if (!tipoUso.equals(existenteNuevo.getTipoUso())) {
                existenteNuevo.setTipoUso(tipoUso);
                cambio = true;
            }
            if (existenteNuevo.getEstado() == null) {
                existenteNuevo.setEstado(1);
                cambio = true;
            }
            return cambio ? productoRepository.save(existenteNuevo) : existenteNuevo;
        }

        if (codigoAnterior != null) {
            Producto existenteAntiguo = actuales.stream()
                    .filter(p -> codigoAnterior.equalsIgnoreCase(p.getCodigo()))
                    .findFirst()
                    .orElse(null);
            if (existenteAntiguo != null) {
                existenteAntiguo.setCodigo(nuevoCodigo);
                existenteAntiguo.setNombre(nombre);
                existenteAntiguo.setDescripcion(descripcion);
                existenteAntiguo.setCategoria(categoria);
                existenteAntiguo.setTipoUso(tipoUso);
                if (existenteAntiguo.getStock() <= 0) {
                    existenteAntiguo.setStock(stockBase);
                }
                existenteAntiguo.setEstado(1);
                return productoRepository.save(existenteAntiguo);
            }
        }

        Producto nuevo = new Producto();
        nuevo.setCodigo(nuevoCodigo);
        nuevo.setNombre(nombre);
        nuevo.setDescripcion(descripcion);
        nuevo.setCategoria(categoria);
        nuevo.setTipoUso(tipoUso);
        nuevo.setPrecio(precio);
        nuevo.setStock(stockBase);
        nuevo.setEstado(1);
        nuevo.setProveedor(proveedor);
        return productoRepository.save(nuevo);
    }

    private AlquilerDetalleProducto productoAlquilado(Producto producto) {
        AlquilerDetalleProducto detalleProducto = new AlquilerDetalleProducto();
        detalleProducto.setProducto(producto);
        detalleProducto.setPrecio(producto.getPrecio());
        return detalleProducto;
    }

    private Entidad entidadCliente(String telefono, String direccion, String correo, Integer estado) {
        Entidad entidad = new Entidad();
        entidad.setTelefono(telefono);
        entidad.setDireccion(direccion);
        entidad.setCorreo(correo);
        entidad.setEstado(estado);
        return entidad;
    }
}
