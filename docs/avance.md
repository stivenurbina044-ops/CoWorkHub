# Avance de CoWorkHub

Corte del 11 de diciembre de 2026. Avance estimado del 65 % sobre el enunciado y los entregables. La estimación describe el progreso y no equivale a una calificación. La [planificación](planificacion.md) recoge el contrato oficial. El [README](../README.md) explica cómo ejecutar y probar la implementación actual.

## Implementación y sustentación

| Área | Implementación | Cómo comprobarla |
| --- | --- | --- |
| Persistencia | JPA relaciona sedes, salas, equipamientos, planes, miembros, cuentas, reservas y servicios. La sala tiene tipo, tarifa, capacidad y estado. La sede indica su horario. Los nombres de sala son únicos por sede. | Arrancar con MySQL 8 y revisar `GET /api/sedes`, `GET /api/salas` y las tablas generadas. |
| Reservas y concurrencia | `BookingService` bloquea primero al miembro y luego a la sala dentro de la transacción. Consulta los solapamientos antes de guardar y cuenta las reservas activas futuras del miembro. Los estados `PENDING` y `CONFIRMED` ocupan la sala. | Crear dos reservas para el mismo horario. En secuencia y en paralelo, una debe responder `201` y la otra `409` con RN-01. |
| Horas y costos | El servicio descuenta las horas incluidas desde `PENDING`. Solo los minutos excedentes se cobran según la tarifa de sala y el descuento del plan. Se usa `BigDecimal` y se redondea a dos decimales. | Crear una reserva con saldo parcial y comprobar `roomCost` y el consumo mensual. |
| Servicios adicionales | `BookingItem` conserva cantidad y precio aplicado. La relación JPA usa cascada y `orphanRemoval`. Los cambios recalculan `servicesCost` y `totalCost` y solo se permiten en `PENDING`. | Crear con dos cafeterías y una impresión. El costo de servicios debe pasar de 37 000 a 36 000 al quitar la impresión. Tras confirmar, una modificación debe devolver RN-10. |
| Estados y cancelaciones | El personal confirma y completa. La reserva controla sus transiciones. La cancelación devuelve horas desde 24 h de anticipación, conserva horas y cobra el 50 % del costo de sala desde 2 h hasta menos de 24 h, y se rechaza por debajo de 2 h. | Probar cancelaciones a 30 h, 5 h y 1 h y verificar el código HTTP, el cargo y el consumo. |
| Seguridad | `AuthService` comprueba BCrypt. `JwtProvider` emite JWT HS256 de 60 minutos. Spring Security reconstruye el principal para cada solicitud y aplica permisos por rol. Las operaciones de reservas también verifican la titularidad. | Usar `/auth/login` y `/auth/perfil`. Comprobar `401` sin token o con firma alterada, y `403` para un miembro que intenta confirmar. |
| Errores y documentación | El manejador global y la configuración de seguridad generan respuestas con `error`, `codigo` y `timestamp`. Swagger UI permite autenticar y consultar los endpoints actuales. | Ejecutar peticiones inválidas y protegidas en Swagger UI y revisar el estado y el cuerpo. |

## Evidencias y escenarios

La compilación actual se comprobó con Java 21 mediante `mvn -o clean compile`. Se realizaron comprobaciones locales directas de cancelaciones y transiciones (6), costos y edición de servicios (5), y JWT (6). Estas comprobaciones no forman una suite versionada.

El usuario confirmó en Swagger, en el puerto `8081`, consultas de sedes, salas y disponibilidad, operaciones principales de reservas, edición de servicios y el flujo de JWT. No se adjuntaron reportes de ejecución exhaustivos.

| Escenario oficial | Evidencia disponible |
| --- | --- |
| 1. Crear con dos servicios | Confirmado en Swagger por el usuario. |
| 2. Solapamiento | Confirmado en Swagger por el usuario. |
| 3. Horarios contiguos | Pendiente en MySQL. |
| 4. Duración de 45 minutos o fuera de horario | Pendiente en MySQL. |
| 5. Cancelación a 30 h | Se confirmó cancelación con más de 24 h en Swagger. Comprobación directa del límite de 24 h. |
| 6. Cancelación a 5 h | Comprobación directa. Pendiente por HTTP con MySQL. |
| 7. Cancelación a 1 h | Comprobación directa. Pendiente por HTTP con MySQL. |
| 8. Confirmar una reserva cancelada | Confirmado en Swagger por el usuario. |
| 9. Acceso de un miembro a la reserva de otro | Pendiente de repetir con JWT. |
| 10. Acceso sin token o con token alterado | Flujo confirmado por el usuario tras las indicaciones de Swagger. |
| 11. Eliminar una sala con reservas futuras | Pendiente en MySQL. |
| 12. Crear una sede sin nombre | Pendiente por HTTP en la versión actual. |
| 13. Solicitudes simultáneas | Pendiente en MySQL. |
| 14. Filtrar miembros suspendidos | Pendiente de incorporar el filtro oficial. |

## Trabajo restante

- Ajustar el modelo y los datos de ejemplo a los nombres, campos y cantidades oficiales.
- Completar las rutas y parámetros del enunciado para miembros, consumo, disponibilidad, filtros de reservas y salud. Revisar permisos, códigos de reglas y separación de responsabilidades en catálogos y miembros.
- Completar Swagger con grupos, ejemplos y respuestas, y exportar `docs/openapi.json`.
- Implementar la interfaz web en HTML, CSS y JavaScript.
- Ejecutar los 14 escenarios en MySQL 8, incluidos concurrencia, excedentes y cancelación con cargo. Guardar la colección de Postman o Insomnia y las evidencias.
- Publicar los commits de las fases y los entregables en GitHub.
