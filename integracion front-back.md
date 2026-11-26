# Integración Frontend y Backend — Guía Explicativa Paso a Paso

Este documento explica, en lenguaje claro y sin tecnicismos innecesarios, **cómo se comunican las pantallas web (Angular)** con **el servidor (Spring Boot)** y **la base de datos en la nube (PostgreSQL en Neon DB)** dentro del sistema **Skylight Generadores**.

Está pensado para que cualquier integrante del equipo —incluso si no programó directamente una vista o un controlador— comprenda con total claridad qué ocurre detrás de cada clic y pueda explicarlo con seguridad en la exposición.

---

## 1. Panorama General: ¿Quién hace qué en el sistema?

Imagina el sistema como un restaurante con **tres áreas bien separadas**:

1. **El Frontend (`formularios-skylight` en Angular — Puerto `4200`)**:
   Es el **salón y el menú** que ve el usuario en su navegador. Muestra tablas, botones, ventanas emergentes (*modales*) y formularios. **No guarda datos por sí mismo**; todo se lo pide o se lo envía al Backend.
2. **El Backend (`tests-productos` en Spring Boot — Puerto `8080`)**:
   Es la **cocina y el jefe de control**. Recibe los pedidos del Frontend en formato JSON, revisa que cumplan las reglas del negocio (por ejemplo: *"¿este equipo está disponible?"* o *"¿la fecha programada es válida?"*) y ordena leer o guardar en la base de datos.
3. **La Base de Datos (`PostgreSQL en Neon DB`)**:
   Es el **almacén permanente en la nube**. Aquí viven las tablas reales (`equipo`, `alquiler`, `alquiler_detalle`, `mantenimiento`, `cliente`, `empresa`, `empleado`, `producto`, etc.). Si apagas tu computadora y la vuelves a prender, los datos siguen ahí.

### ¿Qué permite que el Frontend y el Backend conversen?
- En **Angular** (`src/app/app.config.ts`), se activó `provideHttpClient()`, que es el "teléfono" de Angular para hacer llamadas por internet/red local.
- En **Spring Boot** (`config/CorsConfig.java`), se configuró **CORS**, que es un permiso de seguridad para que el servidor en `localhost:8080` acepte llamadas que vienen desde la página web en `localhost:4200`.

---

## 2. ¿Cómo se cargan las tablas y qué funciones de búsqueda existen?

Cuando entras a cualquiera de las 3 secciones principales (**Equipos**, **Alquiler** o **Mantenimiento**), la página no tiene datos escritos a mano en el código: **los pide en vivo a la base de datos**.

### El ciclo de carga automática (`ngOnInit`)
En Angular, todo componente de listado tiene una función especial llamada `ngOnInit()`. Esta función se ejecuta **automáticamente apenas se abre la pantalla**:

```
Se abre la pantalla  ──►  ngOnInit()  ──►  Servicio Angular (GET)  ──►  Controller Spring Boot  ──►  PostgreSQL
                                                                                                         │
Se dibuja la tabla   ◄──  registros = datos  ◄────────────────────────  Devuelve lista en JSON  ◄────────┘
```

### ¿Qué funciones de consulta y búsqueda se implementaron en cada vista?

#### A. En la vista de Equipos (`equipo-list.ts`)
1. **Listar todos (`cargarEquipos()`)**:
   - Llama a `equipoService.listar()`, que hace `GET http://localhost:8080/equipos`.
   - En el backend, `EquipoController.listarEquipos()` pide a `EquipoService` ejecutar `repoEquipo.findAll()`, trayendo todas las filas de la tabla `equipo` en PostgreSQL.
2. **Búsqueda / Filtro por Sede o Ubicación (`filtrarPorUbicacion()`)**:
   - En la parte superior de la tabla hay un selector de **Sede / Ubicación** (Lima, Arequipa, Cusco, etc.).
   - Cuando eliges una ciudad, se ejecuta `filtrarPorUbicacion()`, que llama a `equipoService.buscarPorUbicacion(ubicacion)`.
   - Esto dispara la petición `GET http://localhost:8080/equipos/ubicacion/Lima`.
   - En el backend, `EquipoController.buscarPorUbicacion(...)` ejecuta la consulta `repoEquipo.findByUbicacion("Lima")` directamente en PostgreSQL y devuelve únicamente los equipos de esa sede.

#### B. En la vista de Alquileres (`alquiler-list.ts`)
- Un alquiler en la base de datos guarda el `entidadId` (el identificador de contacto del cliente o empresa), pero en la tabla queremos mostrar **el nombre real de la empresa o cliente y su RUC/DNI**.
- Para lograrlo, la función `cargarDatos()` usa `forkJoin` (una herramienta de Angular/RxJS que lanza varias consultas al mismo tiempo y espera a que todas respondan):
  1. `GET /alquileres` → trae todos los contratos con sus detalles y accesorios desde `AlquilerController.listarAlquileres()`.
  2. `GET /clientes` y `GET /empresas` → trae los nombres y documentos reales.
- Con eso arma un diccionario en memoria (`mapaEntidades`) para mostrar al instante quién alquiló cada equipo sin tener que volver a preguntar al servidor fila por fila.

#### C. En la vista de Mantenimientos (`mantenimiento-list.ts`)
- Igual que en alquileres, `cargarDatos()` usa `forkJoin` para pedir en paralelo:
  1. `GET /mantenimientos` → trae todas las órdenes de mantenimiento y sus repuestos (`MantenimientoController.listarMantenimientos()`).
  2. `GET /equipos` → para mostrar código, nombre, modelo y sede del generador.
  3. `GET /empleados` → para mostrar nombre completo, DNI y especialidad del técnico asignado.

---

## 3. ¿Cómo funcionan los Modales y cómo saben qué registro quiero ver?

En las tres tablas verás que cada fila tiene al final un botón **"Ver"**. Al presionarlo se abre una ventana emergente (*modal*) con toda la información completa de ese registro.

### Paso 1: Una sola plantilla general de Modal para todo el proyecto
En lugar de programar tres ventanas emergentes distintas, el proyecto tiene **un único componente compartido** ubicado en:
`src/app/shared/components/modal/modal.component.ts` (se invoca con la etiqueta `<app-modal>`).

Este componente funciona como un **"marco reutilizable"** que tiene:
- **Entradas (`@Input()`)**: recibe el texto pequeño amarillo (`eyebrow`), el título principal (`title`) y el subtítulo (`subtitle`).
- **Hueco de contenido (`<ng-content></ng-content>`)**: es un espacio abierto en el centro del modal donde cada vista (Equipos, Alquiler o Mantenimiento) mete sus propias cajitas de datos (`.detail`).
- **Hueco de botones (`<ng-content select="[modal-actions]"></ng-content>`)**: un espacio en el pie del modal para colocar botones de acción adicionales junto al botón "Cerrar".
- **Salida (`@Output() closed`)**: avisa a la pantalla padre cuando el usuario hace clic en la `✕`, en el botón `Cerrar` o en el fondo oscuro.

### Paso 2: ¿Cómo reconoce el modal EXACTAMENTE qué fila quiero ver?
El mecanismo es muy directo y ocurre en **4 pasos simples**:

1. **La tabla dibuja una fila por cada elemento de la base de datos**:
   En el HTML de la tabla existe un bucle `@for (item of registros; track item.id)`. Aquí, la variable `item` representa **el objeto exacto de esa fila** (por ejemplo, el alquiler `ALQ-1` o el equipo `GE-002`, que ya vino con todos sus detalles e insumos desde el backend cuando se cargó la lista).
2. **El botón "Ver" le pasa ese objeto exacto a la función `ver(item)`**:
   Cada fila tiene:
   ```html
   <button type="button" class="btn-view" (click)="ver(item)">Ver</button>
   ```
   Si haces clic en "Ver" en la tercera fila, Angular le entrega a la función `ver(...)` **únicamente el objeto de la tercera fila**.
3. **La variable `seleccionado` guarda ese objeto**:
   En el archivo TypeScript de la lista (`equipo-list.ts`, `alquiler-list.ts` o `mantenimiento-list.ts`) hay una variable que empieza vacía:
   ```ts
   seleccionado: AlquilerResponse | null = null;

   ver(item: AlquilerResponse): void {
     this.seleccionado = item; // ¡Aquí recuerda cuál elegiste!
   }

   cerrar(): void {
     this.seleccionado = null; // Al cerrar, la vuelve a vaciar
   }
   ```
4. **El condicional `@if (seleccionado)` enciende el modal con esos datos**:
   Al final del HTML dice:
   ```html
   @if (seleccionado) {
     <app-modal
       [eyebrow]="'CONTRATO ALQ-' + seleccionado.id"
       [title]="nombreCliente(seleccionado)"
       (closed)="cerrar()"
     >
       <!-- Aquí adentro se leen los campos de "seleccionado" -->
     </app-modal>
   }
   ```
   - Mientras `seleccionado` es `null`, el modal **no existe en pantalla**.
   - En cuanto haces clic en **Ver**, `seleccionado` pasa a contener el registro elegido, Angular detecta que ya no es `null` y muestra el `<app-modal>` rellenando cada campo (`seleccionado.montoGarantia`, `seleccionado.detalles`, `seleccionado.productos`, etc.) con los datos de ese objeto.

### Paso 3: ¿El modal también puede modificar la base de datos? ¡Sí!
En **Alquileres** y **Mantenimientos**, el modal no solo muestra datos, sino que también se comunica con el Backend para actualizar estados en vivo:
- **En el modal de Alquileres**: si el contrato está *Vigente* (`estado === 1`), aparece el botón **"Finalizar y liberar equipo"**. Al pulsarlo, ejecuta `finalizarAlquiler(seleccionado)`, que envía `PATCH http://localhost:8080/alquileres/{id}` al backend. Spring Boot cambia el alquiler a *Finalizado* (`2`) y automáticamente libera el grupo electrógeno pasándolo a *Disponible* (`1`) en PostgreSQL.
- **En el modal de Mantenimientos**: si la orden aún no tiene fecha de ejecución (`!seleccionado.fechaRealizado`), aparece el botón **"Marcar como realizado hoy"**, que envía `PATCH http://localhost:8080/mantenimientos/{id}` guardando la fecha actual en la tabla `mantenimiento` de PostgreSQL.

---

## 4. ¿Cómo funcionan los Formularios de "+ Registrar" de principio a fin?

Cuando el usuario presiona el botón amarillo **`+ Registrar`** en cualquiera de las tres vistas, viaja a la ruta `/registrar` (por ejemplo: `/equipos/registrar`, `/alquiler/registrar` o `/mantenimiento/registrar`).

Veamos el recorrido completo desde que se abre el formulario hasta que el dato queda grabado en PostgreSQL:

```
1. Usuario abre "+ Registrar"
      │
      ▼
2. ngOnInit() pide catálogos reales al Backend (clientes, equipos libres, técnicos, repuestos)
      │
      ▼
3. Usuario llena el formulario ──► Angular valida formatos y fechas en pantalla
      │
      ▼
4. Usuario pulsa "Enviar" ──► función enviar() arma el objeto JSON y llama al Service Angular (POST)
      │
      ▼
5. Controller de Spring Boot (@PostMapping) recibe el JSON y lo pasa al Service Java
      │
      ▼
6. Service Java verifica reglas de negocio y usa Repository.save(...) (@Transactional)
      │
      ▼
7. Hibernate / JPA ejecuta los INSERT en PostgreSQL (Neon DB) y devuelve el registro con su nuevo ID
      │
      ▼
8. Angular muestra mensaje verde de éxito y redirige a la tabla actualizada
```

### Detalle de cada etapa en código:

#### Etapa 1: Preparar las opciones para llenar en el Frontend (`ngOnInit`)
- **En Equipos (`equipo-form.ts`)**: El usuario llena directamente los datos del nuevo generador (código, nombre, modelo, potencia, horómetro, combustible, ubicación y estado).
- **En Alquileres (`alquiler-form.ts`)**: Antes de que el usuario llene nada, `ngOnInit()` consulta al backend:
  - `GET /clientes` y `GET /empresas` → para llenar el desplegable de **Cliente / Empresa**.
  - `GET /equipos` (filtrando `estado === 1`) → para mostrar en el desplegable **solo los equipos que están Disponibles**. Además, cuando el usuario elige un equipo, la función `alCambiarEquipo()` copia automáticamente el horómetro actual de ese equipo en el campo *Horómetro de salida*.
  - `GET /productos` (con `stock > 0`) → para dibujar las tarjetas con *checkbox* de accesorios adicionales (cables, tableros ATS, tanques).
- **En Mantenimientos (`mantenimiento-form.ts`)**: `ngOnInit()` consulta en paralelo `GET /equipos`, `GET /empleados` (técnicos especialistas) y `GET /productos` (filtros, repuestos, kits) para que el usuario seleccione registros reales existentes en la base de datos.

#### Etapa 2: Validaciones en el Frontend (`FormBuilder` y `Validators`)
Cada formulario usa **Formularios Reactivos de Angular (`ReactiveFormsModule`)**:
- `this.fb.group({...})` define cada casilla y sus reglas obligatorias (`Validators.required`, mínimos, máximos y expresiones regulares como códigos válidos).
- Además hay **validadores personalizados**:
  - `validarPeriodoAlquiler` (en `alquiler-form.ts`): comprueba que la `fechaFin` sea posterior a la `fechaInicio`.
  - `fechaPosteriorAHoy` (en `mantenimiento-form.ts`): comprueba que la `fechaProgramada` sea de mañana en adelante (alineado con la regla del servidor).
- La función `tieneError(campo)` revisa si una casilla fue tocada y es inválida para pintarle el borde rojo (`.invalid`) y mostrar el texto de ayuda debajo.

#### Etapa 3: Empaquetado y envío desde Angular (`enviar()`)
Cuando el usuario hace clic en el botón de guardar, se ejecuta la función `enviar()`:
1. Primero revisa `if (this.formulario.invalid)`: si falta algún dato, marca todos los campos (`markAllAsTouched()`) para mostrar los avisos en rojo y **detiene el envío**.
2. Si todo es válido, lee los valores con `this.formulario.getRawValue()` y construye el objeto exacto (`RequestEquipo`, `RequestAlquiler` o `RequestMantenimiento`) que espera el backend.
3. Llama al servicio correspondiente:
   - `equipoService.registrar(request)` → `POST http://localhost:8080/equipos`
   - `alquilerService.registrar(request)` → `POST http://localhost:8080/alquileres`
   - `mantenimientoService.registrar(request)` → `POST http://localhost:8080/mantenimientos`

#### Etapa 4: Recepción y reglas de negocio en el Backend (Spring Boot)
El JSON llega al controlador de Spring Boot (`@RestController`) a través del método anotado con `@PostMapping`:

1. **Caso Registro Simple — `Equipo`**:
   - **Controller**: `EquipoController.registrarEquipo(@RequestBody RequestEquipo request)` convierte el JSON en una entidad `Equipo` usando `EquipoMapperBean`.
   - **Service**: `EquipoService.registrarEquipo(equipo)` verifica con `repoEquipo.existsByCodigo(...)` que no exista otro generador con el mismo código. Si ya existe, lanza un error `409 CONFLICT` (que Angular muestra en una alerta roja clara). Si no existe, llama a `repoEquipo.save(equipo)`.
   - **Base de Datos**: Se inserta una fila nueva en la tabla `equipo` de PostgreSQL.

2. **Caso Cabecera-Detalle — `Alquiler`**:
   - **Controller**: `AlquilerController.registrarAlquiler(@RequestBody RequestAlquiler request)`.
   - **Service (`AlquilerService.procesarRegistroAlquiler`)**: Todo ocurre dentro de `@Transactional` (si algo falla a mitad de camino, no se guarda nada incompleto):
     1. Busca la `Entidad` del cliente o empresa en la BD.
     2. Busca el `Equipo` aplicando bloqueo en base de datos (`findByIdWithLock`) para evitar que dos personas alquilen la misma máquina al mismo tiempo, y comprueba que su estado sea `1` (*Disponible*).
     3. Cambia el estado del equipo a `2` (*Alquilado*) y lo actualiza en la tabla `equipo`.
     4. Verifica que cada producto/accesorio elegido tenga `stock > 0`.
     5. Arma el objeto padre `Alquiler` (cabecera), le agrega el hijo `AlquilerDetalle` y sus `AlquilerDetalleProducto`, y ejecuta `alquilerRepository.save(alquiler)`.
   - **Base de Datos**: Gracias a `CascadeType.ALL`, un solo `.save(alquiler)` inserta automáticamente en **3 tablas**: `alquiler`, `alquiler_detalle` y `alquiler_detalle_productos`, además del `UPDATE` en `equipo`.

3. **Caso Cabecera-Detalle — `Mantenimiento`**:
   - **Controller**: `MantenimientoController.registrarMantenimiento(@RequestBody RequestMantenimiento request)`.
   - **Service (`MantenimientoService.registrarMantenimiento`)**: Dentro de `@Transactional`:
     1. Valida que `fechaProgramada` sea posterior a hoy.
     2. Verifica que el `Equipo`, el `Empleado` (técnico) y los `Producto` (repuestos) existan en la base de datos.
     3. Crea la cabecera `Mantenimiento`, le asocia su `MantenimientoDetalle` con la lista de repuestos y ejecuta `mantenimientoRepository.save(mantenimiento)`.
   - **Base de Datos**: Se insertan automáticamente las filas en `mantenimiento`, `mantenimiento_detalle` y la tabla intermedia `mantenimiento_detalle_productos`.

#### Etapa 5: Confirmación y retorno al listado
- Cuando PostgreSQL termina de guardar, Spring Boot devuelve el registro recién creado (con su nuevo `id` generado por secuencia) y código HTTP `200 OK`.
- En Angular se ejecuta el bloque `next: () => { ... }`: muestra el mensaje verde (`✓ Guardado exitosamente en PostgreSQL`) y tras un segundo navega automáticamente de regreso a la tabla (`this.router.navigate([...])`), la cual vuelve a ejecutar `ngOnInit()` y **muestra en pantalla el nuevo registro recién traído desde la base de datos**.

---

## 5. Resumen Rápido de Archivos Clave (Mapa para ubicarse rápido)

| Qué quieres revisar | Archivo en Frontend (`formularios-skylight`) | Archivo en Backend (`tests-productos`) |
| :--- | :--- | :--- |
| **Permisos de conexión HTTP / CORS** | `src/app/app.config.ts` | `config/CorsConfig.java` |
| **Plantilla general del Modal** | `src/app/shared/components/modal/modal.component.ts` y `.html` | *(Componente visual propio del Frontend)* |
| **Vista y Registro de Equipos** | `src/app/pages/equipos/list/equipo-list.ts`<br>`src/app/pages/equipos/form/equipo-form.ts`<br>`src/app/services/equipo.service.ts` | `cu/adminEquipo/controller/EquipoController.java`<br>`cu/adminEquipo/service/EquipoService.java`<br>`domain/entity/Equipo.java` |
| **Vista y Registro de Alquileres** | `src/app/pages/alquiler/list/alquiler-list.ts`<br>`src/app/pages/alquiler/form/alquiler-form.ts`<br>`src/app/services/alquiler.service.ts` | `cu/adminAlquiler/controller/AlquilerController.java`<br>`cu/adminAlquiler/service/AlquilerService.java`<br>`domain/entity/Alquiler.java` y `AlquilerDetalle.java` |
| **Vista y Registro de Mantenimientos** | `src/app/pages/mantenimiento/list/mantenimiento-list.ts`<br>`src/app/pages/mantenimiento/form/mantenimiento-form.ts`<br>`src/app/services/mantenimiento.service.ts` | `cu/adminMantenimiento/controller/MantenimientoController.java`<br>`cu/adminMantenimiento/service/MantenimientoService.java`<br>`domain/entity/Mantenimiento.java` y `MantenimientoDetalle.java` |
| **Carga de Clientes, Empresas, Técnicos y Productos** | `src/app/services/catalogo.service.ts` | `ClienteController.java`, `EmpresaController.java`, `EmpleadoController.java`, `ProductoController.java` |
