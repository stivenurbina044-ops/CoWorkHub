# CoWorkHub — Planificación del proyecto

Aplicación web para gestionar miembros, planes de membresía, sedes, salas y reservas de una red de coworking.

Esta planificación toma como referencia las 17 tablas del enunciado y los criterios de la rúbrica compartidos para CoWorkHub.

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

| Regla | Comportamiento requerido |
| --- | --- |
| RN-01 | Las reservas `PENDING` y `CONFIRMED` bloquean la sala. Los intervalos contiguos son válidos. La verificación debe resistir solicitudes simultáneas. |
| RN-02 | Duración de 30 minutos a 8 horas, en múltiplos de 30 minutos y dentro de un mismo día. |
| RN-03 | Reserva futura, dentro del horario de la sede y con al menos una hora de anticipación. |
| RN-04 | Sala activa y asistentes dentro de su capacidad. |
| RN-05 | Solo puede reservar un miembro `ACTIVE`. |
| RN-06 | Las reservas activas futuras de un miembro no pueden superar `maxActiveBookings`. |
| RN-07 | Las horas incluidas del mes son gratuitas. El excedente se cobra por hora según `hourlyRate × (1 − overageDiscount)`, expresando el descuento como fracción. Cada servicio suma su cantidad por el precio vigente al agregarlo, guardado en `appliedUnitPrice`. |
| RN-08 | Con al menos 24 horas se devuelven las horas y el cargo es cero. Desde 2 horas y hasta menos de 24 horas se cobra el 50 % del costo de sala. Por debajo de 2 horas se rechaza la cancelación. |
| RN-09 | `PENDING → CONFIRMED → COMPLETED`. Solo `PENDING` y `CONFIRMED` pueden pasar a `CANCELLED`. |
| RN-10 | Los servicios se agregan o quitan únicamente en estado `PENDING`. |
| RN-11 | Son únicos documento, correo y usuario del miembro, nombre de sala dentro de su sede y nombres de equipamiento, servicio y plan. |
| RN-12 | Se impide eliminar sedes con salas, planes con miembros, salas o miembros con reservas, equipamiento en uso y servicios usados. |
| RN-13 | Solo `ADMIN` escribe catálogos. `ADMIN` y `RECEPTIONIST` gestionan miembros y reservas. `MEMBER` consulta catálogos y disponibilidad, opera sus reservas y consulta su consumo. Confirmar y completar corresponde al personal. |

## 3. Modelo entidad-relación objetivo

| Entidad | Tabla | Atributos del enunciado |
| --- | --- | --- |
| `Location` | `locations` | `name`, `city`, `address`, `openingTime`, `closingTime` |
| `Room` | `rooms` | `name`, `type`, `capacity`, `hourlyRate`, `active` |
| `Equipment` | `equipment` | `name` |
| `MembershipPlan` | `membership_plans` | `name`, `includedHoursPerMonth`, `overageDiscount`, `maxActiveBookings` |
| `Member` | `members` | `documentNumber`, `fullName`, `email`, `status` |
| `UserAccount` | `user_accounts` | `username`, `password` (BCrypt), `role` |
| `Booking` | `bookings` | `startTime`, `endTime`, `attendees`, `status`, `roomCost`, `servicesCost`, `totalCost`, `cancellationFee` |
| `AdditionalService` | `additional_services` | `name`, `unitPrice` |
| `BookingItem` | `booking_items` | `quantity`, `appliedUnitPrice` |

```mermaid
erDiagram
    MembershipPlan ||--o{ Member : cubre
    Member o|--o| UserAccount : vincula
    Location ||--o{ Room : contiene
    Room }o--o{ Equipment : "room_equipment"
    Member ||--o{ Booking : solicita
    Room ||--o{ Booking : recibe
    Booking ||--o{ BookingItem : contiene
    AdditionalService ||--o{ BookingItem : detalla
```

`Booking` gestiona sus detalles con cascada y `orphanRemoval`. Cada entidad declara su tabla con `@Table`. `RoomType` admite `MEETING_ROOM`, `PRIVATE_OFFICE` y `DESK`. `BookingStatus` admite `PENDING`, `CONFIRMED`, `COMPLETED` y `CANCELLED`. Los estados de miembro son `ACTIVE` y `SUSPENDED`.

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

| Grupo | Contrato |
| --- | --- |
| Plataforma | Públicos `POST /auth/login`, `GET /actuator/health`, `GET /doc/swagger-ui.html` y `GET /v3/api-docs`. `GET /auth/perfil` requiere autenticación. El JWT vence en 60 minutos. |
| Catálogos | `GET` de lista o por ID para autenticados. `POST`, `PUT` y `DELETE` para ADMIN sobre `/api/sedes`, `/api/salas`, `/api/equipamientos`, `/api/servicios-adicionales` y `/api/planes`. La lista de salas acepta `sedeId`. |
| Miembros | Personal lista con `nombre` y `estado`, registra con `POST`, actualiza con `PUT`, elimina con `DELETE` y aplica `PATCH /api/miembros/{id}/suspender` o `/activar`. El miembro puede consultar su ficha y su consumo en `GET /api/miembros/{id}/consumo?mes=yyyy-MM`. |
| Disponibilidad | `GET /api/disponibilidad` para autenticados con `sedeId`, `fecha`, `horaInicio`, `horaFin` y filtros opcionales `capacidadMinima` y `equipamientoIds`. |
| Reservas | `POST /api/reservas`, `GET /api/reservas/{id}` y listado por `miembroId`, `salaId` con `fecha`, o `estado`. El miembro lista únicamente por su propio ID. |
| Operaciones de reserva | Bajo `/api/reservas/{id}`, `POST /servicios`, `DELETE /servicios/{servicioId}` y `POST /cancelar` admiten al personal y al titular. `POST /confirmar` y `POST /completar` son del personal. |
| Respuestas | `201` al crear, `200` en otros éxitos y sin cuerpo al eliminar. `400` formato inválido, `401` token ausente o inválido, `403` sin permiso, `404` recurso inexistente y `409` regla de negocio o duplicado. |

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

## 7. Escenarios de aceptación oficiales

| N.º | Escenario | Resultado y trazabilidad |
| --- | --- | --- |
| 1 | Reservar sala libre con dos servicios | `201`, costo calculado. RF-04, RN-07. |
| 2 | Reservar con solapamiento | `409`, RN-01. RF-04. |
| 3 | Reservar de 10:00 a 11:00 tras otra reserva de 09:00 a 10:00 | `201`. RF-04, RN-01. |
| 4 | Reservar 45 minutos o fuera del horario de la sede | `409`. RF-04, RN-02 y RN-03. |
| 5 | Cancelar con 30 horas de anticipación | `200`, cargo cero. RF-08, RN-08. |
| 6 | Cancelar con 5 horas de anticipación | `200`, cargo del 50 % del costo de sala. RF-08, RN-08. |
| 7 | Cancelar con 1 hora de anticipación | `409`. RF-08, RN-08. |
| 8 | Confirmar una reserva cancelada | `409`. RF-07, RN-09. |
| 9 | Consultar la reserva de otro miembro | `403`. RF-05 y RF-12, RN-13. |
| 10 | Acceder sin JWT o con un JWT alterado | `401`. RF-12. |
| 11 | Eliminar una sala con reservas futuras | `409`. RF-01, RN-12. |
| 12 | Crear una sede sin nombre | `400`. RF-01. |
| 13 | Enviar dos reservas simultáneas para la misma sala y horario | Un `201` y un `409`. RF-04, RN-01. |
| 14 | Listar miembros con `estado=SUSPENDED` | `200`, solo miembros suspendidos. RF-02. |

## 8. Aclaraciones pendientes

- RN-07 y RN-08 indican cuándo se devuelve el saldo en cancelaciones anticipadas. Falta confirmar si la cancelación con cargo conserva las horas y desde qué estado se imputan las horas al consumo mensual.
- La tabla 17 y la rúbrica compartida agrupan y ponderan los criterios de forma diferente. El alcance técnico incluye los criterios de ambas referencias.
