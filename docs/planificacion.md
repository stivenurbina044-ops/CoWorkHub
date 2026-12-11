# CoWorkHub — Planificación del proyecto

Aplicación web para gestionar miembros, planes de membresía, sedes, salas y reservas de una red de coworking.

Este borrador recoge los requisitos visibles en el enunciado. El contenido de las tablas 1 a 17 y de `rubrica.md` está pendiente. Las decisiones provisionales se indican en cada sección.

## 1. Requerimientos

### Funcionales

| Área | Requerimiento |
| --- | --- |
| Autenticación | Permitir el inicio de sesión y aplicar los permisos de `ADMIN`, `RECEPTIONIST` y `MEMBER`. |
| Catálogos | Administrar sedes, salas, equipamientos, servicios adicionales y planes. Cada catálogo contempla cinco operaciones. |
| Miembros | Crear `Member` y `UserAccount` en la misma operación de registro. Admitir miembros precargados sin cuenta y los estados `ACTIVE` y `SUSPENDED`. |
| Disponibilidad | Consultar qué salas se pueden reservar. |
| Reservas | Permitir a los empleados reservar a nombre de miembros. Permitir a los miembros operar sobre sus propias reservas según los permisos del enunciado. |
| Consumo | Controlar las horas que cada miembro consume en el mes y mostrarle las horas restantes de su plan. |
| Cancelaciones | Aplicar la misma regla de cobro a las cancelaciones. |

### No funcionales y técnicos

- Java 21, Spring Boot 4.1.x y Maven en el backend. HTML, CSS y JavaScript en el frontend. MySQL 8 como base de datos.
- Arranque con `mvn spring-boot:run` y configuración de la conexión mediante variables de entorno.
- API REST con `Authorization: Bearer <token>` en las rutas protegidas. Las contraseñas de prueba se cargan como hashes BCrypt.
- Respuestas de error con los campos `error`, `codigo` y `timestamp`.
- Control de solapamientos ante solicitudes simultáneas y un `Clock` inyectable para probar reglas dependientes de la hora.
- Pruebas de la API mediante Swagger UI, Postman o Insomnia y `curl`.

## 2. Reglas de negocio

| Regla | Confirmado | Pendiente de validar |
| --- | --- | --- |
| RN-01 | Una sala no puede quedar reservada dos veces para el mismo horario. | Límites del intervalo y estados que ocupan la sala. |
| RN-03 y RN-08 | Dependen de la hora actual. | Texto exacto, límites y tratamiento de la zona horaria. |
| RN-05 | Un miembro suspendido no puede reservar. | Efecto sobre reservas previas. |
| Consumo mensual | Las reservas consumen horas del plan del miembro. | Mes de imputación, redondeo, cruces de mes y cambios de plan. |
| Cancelación | Se aplica una regla uniforme de cobro. | Umbral, fórmula y efecto sobre el saldo de horas. |
| Titularidad | Un miembro que solicita datos de otro recibe `403`. | Operaciones en las que se aplica el filtro de titularidad. |
| Cuentas | Los empleados tienen cuenta y los miembros pueden tenerla. El alta por API crea ambas entidades en la misma transacción. | Campos requeridos en la solicitud y reglas de unicidad. |

## 3. Modelo entidad-relación

Modelo preliminar. Los nombres definitivos de tablas, atributos y restricciones se validarán con las tablas 2 y 3.

```mermaid
erDiagram
    MembershipPlan ||--o{ Member : asignado_a
    Member o|--o| UserAccount : vinculado_a
    Location ||--o{ Room : contiene
    Member ||--o{ Reservation : titular_de
    Room ||--o{ Reservation : reservada_en
```

- `Member` guarda documento, nombre, correo, estado y plan.
- `UserAccount` representa la cuenta de acceso. Una cuenta `MEMBER` tiene un miembro asociado. Las cuentas `ADMIN` y `RECEPTIONIST` pertenecen a empleados sin plan ni consumo de horas.
- `Equipment` y `AdditionalService` forman parte del modelo. Sus relaciones y posibles tablas intermedias están pendientes.
- Las entidades, atributos y tablas se nombran en inglés. Cada entidad declara su nombre de tabla mediante `@Table`.

## 4. Estructura de carpetas propuesta

```text
CoWorkHub/
├── pom.xml
├── README.md
├── docs/
│   ├── planificacion.md
│   ├── openapi.json
│   └── coworkhub.postman_collection.json
└── src/
    ├── main/
    │   ├── java/com/coworkhub/
    │   │   ├── auth/
    │   │   ├── catalog/
    │   │   ├── member/
    │   │   ├── reservation/
    │   │   └── common/
    │   └── resources/
    │       ├── application.properties
    │       ├── import.sql
    │       ├── migration.sql
    │       └── static/
    │           ├── index.html
    │           ├── css/
    │           └── js/
    └── test/java/com/coworkhub/
```

Se propone servir el frontend desde Spring Boot para compartir origen con la API y arrancar ambos con un solo comando. El enunciado pide `import.sql` y `migration.sql`. Antes de implementarlos se documentará el flujo de ejecución de cada archivo para evitar cargas duplicadas.

## 5. Inventario de endpoints

La base local es `http://localhost:8080`. Las rutas privadas requieren el encabezado Bearer. Las tablas 6 a 11 determinan el contrato final.

| Grupo | Ruta u operación | Acceso y detalles |
| --- | --- | --- |
| Autenticación y plataforma | Inicio de sesión y funciones de plataforma | Ruta, cuerpo y permisos por confirmar con la tabla 6. |
| Catálogos | `/api/sedes`, `/api/salas`, `/api/equipamientos`, `/api/servicios-adicionales`, `/api/planes` | Borrador de operaciones: listar, consultar por ID, crear, actualizar y eliminar. Métodos y roles según la tabla 7. |
| Miembros | `POST /api/miembros` | Confirmado para `ADMIN` y `RECEPTIONIST`. Crea el miembro y su cuenta. Otras operaciones según la tabla 8. |
| Disponibilidad | Consulta de disponibilidad | Ruta, filtros, acceso y respuesta según la tabla 9. |
| Reservas | Creación, consulta y cancelación | Rutas, métodos y permisos según la tabla 10. Un miembro solo puede acceder a sus propios datos. |
| Respuestas | Formato común de error | Estados HTTP y códigos según la tabla 11. |

La ficha final de cada endpoint incluirá método, ruta, roles, titularidad, datos de entrada, respuesta y errores.

## 6. Plan por fases

| Fase | Trabajo | Criterio de cierre |
| --- | --- | --- |
| 1. Especificación | Revisar las tablas y la rúbrica. Completar reglas, modelo, endpoints y criterios de aceptación. | Los 14 escenarios quedan identificados y vinculados a reglas y endpoints. |
| 2. Persistencia | Completar entidades, repositorios, restricciones y scripts SQL. | MySQL 8 crea el esquema y carga datos de prueba reproducibles. |
| 3. Casos de uso | Implementar catálogos, miembros, disponibilidad, reservas, consumo y cancelaciones. | Se verifican las transacciones, la concurrencia y los límites de tiempo. |
| 4. Seguridad y API | Aplicar autenticación, roles, titularidad y respuestas de error. Configurar Swagger UI. | Se comprueban los permisos y se exporta `docs/openapi.json`. |
| 5. Frontend | Conectar las operaciones de cada rol con la API. | Los flujos se pueden ejecutar desde la web y muestran errores de la API. |
| 6. Aceptación y entrega | Ejecutar los 14 escenarios, completar la colección, el README y las evidencias, y publicar en GitHub. | Cada fase tiene su commit y el repositorio contiene todos los entregables. |

El README final incluirá descripción, autor, tecnologías, requisitos, instalación de MySQL local o con Docker, variables de entorno, arranque del backend y frontend, roles, usuarios de prueba, acceso local a Swagger UI y evidencias.

Los insumos pendientes para cerrar esta planificación son el enunciado con las tablas completas y `rubrica.md`. La publicación requiere el destino de GitHub.

## 7. Decisiones provisionales para empezar sin las tablas originales

Estas decisiones forman una especificación de trabajo del proyecto. Sus valores y escenarios quedan sujetos a revisión si aparece la rúbrica.

| Tema | Decisión inicial |
| --- | --- |
| Zona horaria | Usar `America/Bogota` para las fechas y horas del negocio y UTC para las marcas de tiempo de los errores. |
| Intervalos | Usar inicio inclusivo y fin exclusivo. Una reserva puede empezar justo al terminar otra. Solo las reservas confirmadas ocupan la sala. |
| Anticipación | Exigir que el inicio sea posterior a la hora actual y que el fin sea posterior al inicio. |
| Consumo | Exigir inicio y fin con precisión de minutos, medir el consumo en minutos y asignarlo al mes en que comienza la reserva. Verificar el saldo al confirmar la reserva. |
| Cancelación | Permitir cancelar antes del inicio. Con 24 horas o más de antelación se devuelve todo el consumo. Con menos de 24 horas se conserva el consumo completo. Una cancelación libera la sala. |
| Concurrencia | Bloquear el miembro y la sala dentro de la transacción antes de volver a comprobar el saldo y el cruce de horarios. Mantener el mismo orden de bloqueo en las operaciones que necesiten ambos recursos. |
| Catálogos | Permitir lectura con cualquier cuenta autenticada y reservar las escrituras para `ADMIN`. |
| Operación diaria | Permitir a `ADMIN` y `RECEPTIONIST` gestionar miembros y operar sus reservas. Un `MEMBER` opera sobre sus propios datos. |
| Equipamientos y servicios | Asociar equipamientos a salas y servicios adicionales a reservas. Permitir cantidad en un servicio contratado. |

### Escenarios de aceptación propuestos

1. Inicio de sesión con credenciales válidas.
2. Rechazo de credenciales incorrectas.
3. Rechazo de una operación protegida sin token.
4. Acceso denegado al modificar un catálogo como miembro.
5. Registro de un miembro con su cuenta en una sola operación.
6. Un empleado reserva para un miembro sin cuenta.
7. Un miembro consulta sus reservas y su saldo.
8. Un miembro recibe `403` al solicitar datos de otro.
9. Rechazo de una reserva para un miembro suspendido.
10. Consulta de disponibilidad con reservas consecutivas permitidas.
11. Dos solicitudes simultáneas sobre el mismo horario producen una sola reserva confirmada.
12. Rechazo de una reserva que supera el saldo mensual.
13. Una cancelación con al menos 24 horas de anticipación devuelve los minutos consumidos.
14. Una cancelación con menos de 24 horas de anticipación libera la sala y conserva el consumo.
