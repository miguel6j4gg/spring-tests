# Guía de Exposición y Casos de Prueba en Vivo (Rúbrica 20/20)

Proyecto: **Skylight Generadores E.I.R.L.**  
Arquitectura: **Angular (`formularios-skylight`, puerto `4200`)** + **Spring Boot 4 / Java 21 (`tests-productos`, puerto `8080`)** + **PostgreSQL en la nube (Neon DB)**.

---

## 1. Cómo levantar el sistema antes de presentar

Abran **dos terminales** separadas:

### Terminal 1 — Backend (Spring Boot)
```bash
cd tests-productos
./mvnw spring-boot:run
```
> Esperar hasta ver en consola: `Base de datos de Neon actualizada con éxito` y `Tomcat started on port 8080`.

### Terminal 2 — Frontend (Angular)
```bash
cd formularios-skylight
npm start
```
> Abrir en el navegador: **http://localhost:4200**

---

## 2. Mapa exacto contra la Rúbrica (/20 puntos)

### A. Dos CRUD completos para mantenimiento de catálogos (6 / 6 puntos)

Ambos catálogos cumplen con **Registrar (`POST`), Consultar todos (`GET`), Consultar por ID (`GET /{id}`), Actualizar (`PUT /{id}`) y Eliminar (`DELETE /{id}`)**, aplicando DTOs (`record`), `@Valid` Bean Validation, Mappers dedicados, `@Transactional` y protección de integridad referencial:

| Catálogo | Ruta en Angular | Endpoints REST en Spring Boot | Validaciones y Buenas Prácticas |
| :--- | :--- | :--- | :--- |
| **CRUD 1: Equipos (Grupos Electrógenos)** | `/equipos`<br>`/equipos/registrar`<br>`/equipos/editar/:id` | `POST /equipos`<br>`GET /equipos`<br>`GET /equipos/{id}`<br>`GET /equipos/ubicacion/{sede}`<br>`PUT /equipos/{id}`<br>`DELETE /equipos/{id}` | - Unicidad de código patrimonial (`409 Conflict`).<br>- Potencia `> 0`, horómetro `>= 0`, formato de código.<br>- Impide cambiar estado manualmente si tiene alquiler vigente (`409`).<br>- Impide borrado físico si tiene historial de alquileres o mantenimientos (`409`). |
| **CRUD 2: Productos (Repuestos, Filtros y Accesorios)** | `/productos`<br>`/productos/registrar`<br>`/productos/editar/:id` | `POST /productos`<br>`GET /productos`<br>`GET /productos/{id}`<br>`GET /productos/categoria/{cat}`<br>`PUT /productos/{id}`<br>`DELETE /productos/{id}` | - Unicidad de código SKU (`409 Conflict`).<br>- Precio `> 0`, stock entero `>= 0`, estado activo/inactivo.<br>- Impide eliminar físicamente repuestos/accesorios ya vinculados a contratos u órdenes de taller (`409`). |

---

### B. Tres Procesos de Negocio NO CRUD (10 / 10 puntos)

| Proceso de Negocio | Ruta en Angular | Endpoints de Negocio | Flujos Cubiertos y Reglas Transaccionales |
| :--- | :--- | :--- | :--- |
| **Proceso 1: Contratación y Reserva de Alquiler** | `/alquiler`<br>`/alquiler/registrar` | `POST /alquileres`<br>`POST /alquileres/{id}/cancelar`<br>`GET /alquileres/por-modelo` | - **Flujo principal**: Bloqueo pesimista (`@Lock(PESSIMISTIC_WRITE)`) sobre `Equipo` y `Producto`, cambia equipo a *Alquilado* (`2`), registra garantía *En custodia* (`0`) y **descuenta stock** (`-1`) de cada accesorio despachado.<br>- **Flujo alternativo (Cancelación)**: `POST /alquileres/{id}/cancelar` exige motivo, anula el contrato (`estado = 3`), libera la garantía, **repone stock** (`+1`) de accesorios y devuelve el equipo a *Disponible* (`1`). |
| **Proceso 2: Devolución, Inspección Técnica y Liquidación** | `/devolucion` | `POST /alquileres/{id}/devolucion` | - Valida que el contrato esté *Vigente*, que `fechaRetorno >= fechaInicio` y que **`horometroRetorno >= horometroSalida`** (`400 Bad Request` si es regresivo).<br>- Calcula días pactados, días reales, **días y recargo por mora**, horas efectivas trabajadas y **repone el stock** de accesorios retornados.<br>- **Flujo A (`CONFORME`)**: Actualiza horómetro real del equipo, devuelve o ejecuta garantía según decisión, y libera el equipo a *Disponible* (`1`).<br>- **Flujo B (`CON_FALLA`)**: Ejecuta obligatoriamente la garantía (`estadoGarantia = 2`), pasa el equipo a *En mantenimiento* (`3`) para impedir nuevos alquileres y **autogenera una Orden de Mantenimiento Correctivo** en taller. |
| **Proceso 3: Programación y Ejecución de Mantenimiento con Consumo de Repuestos** | `/mantenimiento`<br>`/mantenimiento/registrar` | `POST /mantenimientos`<br>`POST /mantenimientos/{id}/ejecutar`<br>`PATCH /mantenimientos/{id}/reprogramar`<br>`POST /mantenimientos/{id}/cancelar` | - **Flujo 1 (Programar)**: Valida `fechaProgramada > hoy`, técnico activo, stock disponible de repuestos y **rechaza (`409`) intervenir equipos actualmente alquilados**; bloquea el equipo en *En mantenimiento* (`3`).<br>- **Flujo 2 (Ejecutar)**: Registra informe técnico y nuevo horómetro, **descuenta transaccionalmente el stock** de repuestos con bloqueo pesimista (`PESSIMISTIC_WRITE`) y **libera el equipo a *Disponible* (`1`)**.<br>- **Flujo 3 (Reprogramar)**: Cambia fecha programada y/o técnico en órdenes pendientes.<br>- **Flujo 4 (Cancelar)**: Cancela la orden sin descontar repuestos y restaura el equipo a *Disponible* (`1`). |

---

## 3. Guion de Casos de Prueba en Vivo (Como Usuarios Reales)

Durante la presentación, el docente pedirá probar casos críticos y de disputa. Sigan estos pasos exactos desde el navegador:

### Caso de Prueba 1 — CRUD Completo (Crear → Consultar por ID → Editar → Eliminar + Protección)
1. Entrar a **`Productos (CRUD)`** (`/productos`) → clic en **`+ Registrar producto`**.
2. Crear `PROD-900` (*Filtro Separador Demo*, categoría *Filtros*, precio `95`, stock `12`).
3. En la barra superior **"Consultar por ID"**, escribir el ID recién creado y pulsar **`Buscar ID`** (ejecuta `GET /productos/{id}` en vivo y abre el modal). Probar también un ID inexistente como `9999` para mostrar el manejo limpio del error `404`.
4. Pulsar **`Editar`**, cambiar el stock a `20` y guardar (`PUT /productos/{id}`).
5. Pulsar **`Eliminar`** sobre `PROD-900` → se elimina (`204 No Content`).
6. Intentar **`Eliminar`** un producto histórico como `PROD-001` → mostrar cómo el backend protege la integridad referencial respondiendo `409 Conflict` con un mensaje explicativo claro.

### Caso de Prueba 2 — Disputa Concurrente entre Dos Usuarios Reales (Proceso 1)
> *Equivalente directo al ejemplo del docente de dos pacientes disputando la misma cita a la misma hora.*
1. Verificar en **`Equipos (CRUD)`** un generador en estado **Disponible** (ej. `GE-003`).
2. Abrir **dos ventanas del navegador lado a lado** en `http://localhost:4200/alquiler/registrar` (simulando a dos asesores comerciales atendiendo a dos empresas distintas).
3. En la **Ventana A**, elegir *Constructora Graña y Montero*, seleccionar el equipo **`GE-003`**, un accesorio con stock y llenar lugar/observaciones.
4. En la **Ventana B**, elegir *Mining Corp Perú*, seleccionar **el mismo equipo `GE-003`**, fechas y observaciones.
5. Hacer clic en **`Confirmar alquiler →`** en ambas ventanas casi al mismo tiempo:
   - **Resultado esperado**: Gracias a `@Lock(LockModeType.PESSIMISTIC_WRITE)` en PostgreSQL, **solo la primera transacción gana** (`200 OK`), cambia `GE-003` a *Alquilado* y descuenta el stock del accesorio. La segunda ventana recibe **`409 Conflict`** (*"El equipo GE-003 no se encuentra disponible para alquiler. Estado actual: Alquilado"*) y refresca automáticamente el catálogo para que ya no aparezca disponible.

### Caso de Prueba 3 — Devolución con Validación de Horómetro, Falla Técnica y Pase Automático a Taller (Proceso 2)
1. En **`1. Alquiler`**, ubicar el contrato vigente recién creado y pulsar **`Devolver`** (o ir a **`2. Devolución`**).
2. **Prueba de entrada inválida**: Si el horómetro de salida fue `420 h`, escribir `390` en *Horómetro de retorno* y enviar → el backend rechaza con **`400 Bad Request`** indicando que el horómetro no puede retroceder.
3. Corregir horómetro a `460`, elegir una fecha posterior a la fecha de fin para evidenciar el **cálculo automático de mora**, cambiar *Resultado de inspección* a **`CON FALLA / AVERÍA`**, elegir un técnico inspector y escribir el diagnóstico (*"Fuga en sello de bomba de inyección"*).
4. Pulsar **`Registrar devolución y emitir liquidación →`**:
   - Se emite en pantalla el **Acta de Liquidación**: calcula horas trabajadas (`40 h`), recargo por mora, **ejecuta la garantía** (`$ 0` devuelto), reingresa los accesorios al stock de `Productos`, pasa el generador a **En mantenimiento** (no queda disponible averiado) y muestra el código de la **Orden Correctiva `MNT-#` autogenerada**.

### Caso de Prueba 4 — Ejecución de Mantenimiento con Consumo Transaccional de Repuestos y Liberación (Proceso 3)
1. Anotar en **`Productos (CRUD)`** el stock actual de un repuesto (ej. `PROD-004 Filtro de Aceite`, stock `50`).
2. Ir a **`3. Mantenimiento`** (`/mantenimiento`), ubicar la orden **Programada** (`MNT-#` autogenerada o una nueva creada desde `+ Programar mantenimiento`).
3. Mostrar que también se puede **`Reprogramar`** la fecha o **`Cancelar`** (liberando el equipo sin gastar repuestos).
4. Pulsar **`Ejecutar`**, marcar `PROD-004` con `2` unidades consumidas, escribir el informe técnico (*"Cambio de sellos, filtros y prueba de carga al 100% superada"*) y confirmar:
   - La orden pasa a **Realizado**.
   - En **`Equipos (CRUD)`**, el generador vuelve automáticamente a estado **Disponible** con su nuevo horómetro.
   - En **`Productos (CRUD)`**, el stock de `PROD-004` bajó exactamente en `-2` unidades (`48`).

---

## 4. Preguntas Frecuentes del Docente (Respuestas Clave para el Equipo)

- **¿Cómo evitan que dos usuarios alquilen el mismo equipo o agoten el mismo repuesto a la vez?**  
  Aplicamos **bloqueo pesimista a nivel de fila en PostgreSQL** (`SELECT ... FOR UPDATE`) mediante `@Lock(LockModeType.PESSIMISTIC_WRITE)` en `EquipoRepository.findByIdWithLock` y `ProductoRepository.findByIdWithLock` dentro de métodos `@Transactional`. La segunda petición espera a que la primera haga `COMMIT` y, al leer el nuevo estado (`Alquilado` o sin stock), aborta limpiamente con `409 Conflict`.
- **¿Por qué usan `record` DTOs y Mappers en lugar de recibir `@Entity` en los Controllers?**  
  Para desacoplar el contrato JSON de la base de datos, evitar vulnerabilidades de *Mass Assignment* o ciclos infinitos de serialización JPA, y aplicar validaciones declarativas (`@Valid`, `@NotBlank`, `@Positive`) antes de tocar la capa de negocio.
- **¿Cómo manejan los errores de forma uniforme?**  
  Con `@RestControllerAdvice` en `HandleErrorAdvice.java`, que intercepta errores de validación (`400`), recursos inexistentes (`404`), conflictos de estado o integridad referencial (`409`) y formatos JSON inválidos (`400`), devolviendo mensajes legibles que Angular presenta directamente en alertas contextuales.
