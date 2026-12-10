# CoWorkHub

Aplicación web para gestionar una red de coworking. El sistema administra sedes, salas, equipamientos, servicios adicionales, planes, miembros y reservas. Controla la disponibilidad de las salas, el consumo mensual de cada miembro y el impacto de las cancelaciones sobre el saldo.

## Alcance y estado

| Área | Funcionalidad | Estado |
| --- | --- | --- |
| Catálogos | Gestión de sedes, salas, equipamientos, servicios adicionales y planes | API implementada |
| Miembros | Registro de miembro y cuenta en la misma transacción, consulta de perfiles y cambio de estado | API implementada |
| Reservas | Consulta de disponibilidad, alta, consulta y cancelación de reservas, y saldo mensual | API implementada |
| Seguridad | Inicio de sesión, autenticación Bearer, permisos y titularidad | Implementada |
| Interfaz web | Operación de los flujos desde el navegador con HTML, CSS y JavaScript | Pendiente |
| Validación y entrega | Pruebas con MySQL, colección de aceptación, OpenAPI y evidencias | En curso |

## Tecnologías y configuración

El backend utiliza Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA y Maven. La API REST se documenta con springdoc y Swagger UI. La base de datos es MySQL 8 y admite una instalación local o en Docker.

| Variable | Valor predeterminado | Función |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/coworkhub` | Conexión JDBC |
| `DB_USER` | `coworkhub` | Usuario de MySQL |
| `DB_PASSWORD` | Configurada por entorno | Contraseña de MySQL |
| `DB_DDL_AUTO` | `validate` | Validación del esquema. El modo `create` recrea las tablas y carga los datos de prueba. |
| `SERVER_PORT` | `8080` | Puerto HTTP de la aplicación |

La aplicación se ejecuta desde Maven con `mvn spring-boot:run`. La interfaz web se servirá desde Spring Boot. [Swagger UI](http://localhost:8080/swagger-ui/index.html) · [OpenAPI en ejecución](http://localhost:8080/v3/api-docs)

## Roles

| Rol | Alcance |
| --- | --- |
| `ADMIN` | Administración de catálogos y miembros. Operación de reservas a nombre de miembros. |
| `RECEPTIONIST` | Consulta de catálogos, gestión de miembros y operación de reservas a su nombre. |
| `MEMBER` | Consulta de catálogos y disponibilidad. Acceso a su perfil, reservas y saldo. |

Un miembro puede existir sin cuenta. Los empleados tienen cuenta y operan las reservas de los miembros.

## Modelo y reglas de negocio

```mermaid
erDiagram
    Location ||--o{ Room : contiene
    Room }o--o{ Equipment : incluye
    MembershipPlan ||--o{ Member : asignado_a
    Member o|--o| UserAccount : vinculado_a
    Member ||--o{ Reservation : titular_de
    Room ||--o{ Reservation : ocupa
    Reservation ||--o{ ReservationServiceItem : incluye
    AdditionalService ||--o{ ReservationServiceItem : contratado_en
```

- Una sala solo admite una reserva confirmada por intervalo. Una reserva puede comenzar justo cuando termina otra. Los bloqueos transaccionales protegen el horario y el saldo ante solicitudes simultáneas.
- Los miembros suspendidos quedan impedidos de crear reservas. Cada miembro autenticado solo puede acceder a sus propios datos.
- El consumo se registra en minutos y se imputa al mes en que comienza la reserva. Los horarios de negocio corresponden a `America/Bogota`.
- Con al menos 24 horas de antelación, la cancelación devuelve el consumo completo. Con menos de 24 horas, conserva el consumo. En ambos casos se libera la sala. La cancelación debe ocurrir antes del inicio.
- El token Bearer vence en una hora y el servidor lo conserva en memoria. Las cuentas utilizan BCrypt y los errores de negocio incluyen `error`, `codigo` y `timestamp`.

El plazo de cancelación, la imputación mensual y los escenarios de aceptación corresponden a la especificación de trabajo del proyecto. Su validación contra las tablas originales del enunciado y la rúbrica queda pendiente.

## API y datos de prueba

| Grupo | Rutas |
| --- | --- |
| Autenticación | `POST /api/auth/login`, `GET /api/auth/me` |
| Catálogos | `/api/sedes`, `/api/salas`, `/api/equipamientos`, `/api/servicios-adicionales`, `/api/planes` |
| Miembros | `GET /api/miembros`, `POST /api/miembros`, `GET /api/miembros/{id}`, `PATCH /api/miembros/{id}/estado`, `GET /api/miembros/{id}/saldo` |
| Disponibilidad | `GET /api/disponibilidad` |
| Reservas | `GET /api/reservas`, `POST /api/reservas`, `GET /api/reservas/{id}`, `POST /api/reservas/{id}/cancelar` |

[import.sql](src/main/resources/import.sql) carga los datos iniciales al recrear el esquema. [migration.sql](src/main/resources/migration.sql) contiene los mismos datos para una carga manual sobre un esquema vacío. Ambos incluyen reservas con fechas relativas y las cuentas de prueba `admin`, `recepcion` y `ana`. La contraseña de demostración de esas cuentas es `CoworkDemo2026!`. También hay ejemplos de miembros sin cuenta y de miembros suspendidos.

## Entregables

- Repositorio GitHub con código fuente del backend y frontend, y commits por fase.
- Scripts `import.sql` y `migration.sql` con datos reproducibles.
- Colección Postman o Insomnia con 14 escenarios y exportación `docs/openapi.json`.
- Evidencias de funcionamiento con MySQL, Swagger UI y la interfaz web.

Los escenarios cubren credenciales válidas e inválidas, ausencia de token, permisos de catálogo, alta conjunta de miembro y cuenta, reserva para un miembro sin cuenta, consulta del saldo propio, rechazo del acceso a datos ajenos, miembro suspendido, horarios consecutivos, concurrencia, saldo insuficiente y los dos plazos de cancelación.
