# CoWorkHub

Aplicación web para gestionar sedes, salas, equipamientos, servicios adicionales, planes, miembros y reservas de una red de coworking.

## Integrante

Trabajo individual de Stiven ([stivenurbina044-ops](https://github.com/stivenurbina044-ops)).

## Tecnologías

- Backend en Java 21 con Spring Boot 4.1.2, Spring Security y Spring Data JPA.
- MySQL 8 para persistencia y Maven para compilación.
- API REST documentada con OpenAPI y Swagger UI mediante springdoc.
- Frontend previsto en HTML, CSS y JavaScript.

## Requisitos previos

- JDK 21, Git y Maven. La compilación se verificó con Maven 3.9.5.
- MySQL 8 local o Docker para ejecutar MySQL en un contenedor.
- Un navegador para Swagger UI y el frontend.

## Instalación

```bash
git clone https://github.com/stivenurbina044-ops/CoWorkHub.git
cd CoWorkHub
mvn clean test
```

Maven resuelve las dependencias declaradas en `pom.xml`. La aplicación requiere la base y una cuenta MySQL con permisos sobre ella.

## Preparar MySQL

La creación de una base local de desarrollo requiere una sesión de MySQL con permisos de administración.

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4;
CREATE USER 'coworkhub'@'localhost' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'localhost';
```

Si la política local rechaza la contraseña de ejemplo, la cuenta puede crearse con un valor que cumpla esa política. Ese valor corresponde a `DB_PASSWORD`.

MySQL 8.4 en Docker con un volumen persistente:

```bash
docker run -d --name coworkhub-mysql \
  -e MYSQL_DATABASE=coworkhub \
  -e MYSQL_USER=coworkhub \
  -e MYSQL_PASSWORD=coworkhub \
  -e MYSQL_ROOT_PASSWORD=root \
  -p 3306:3306 \
  -v coworkhub-datos:/var/lib/mysql \
  mysql:8.4
docker logs -f coworkhub-mysql
```

El mensaje `ready for connections` indica que MySQL acepta conexiones. El puerto alternativo es 3307, con el mismo ajuste en `DB_URL`.

## Variables de entorno

| Variable | Valor predeterminado | Uso |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/coworkhub` | URL JDBC. |
| `DB_USER` | `coworkhub` | Usuario de MySQL. |
| `DB_PASSWORD` | Obligatoria | Contraseña de MySQL. |
| `DB_DDL_AUTO` | `validate` | El modo `create` recrea las tablas y carga `import.sql` en una base de prueba desechable. |
| `JWT_SECRET` | Obligatoria | Clave de firma de al menos 32 bytes codificada en Base64. |
| `SERVER_PORT` | `8080` | Puerto HTTP del backend. |

## Ejecución del backend

Desde el directorio del proyecto, con MySQL disponible:

```bash
export JWT_SECRET="$(openssl rand -base64 32)"
DB_PASSWORD=coworkhub DB_DDL_AUTO=create mvn spring-boot:run
```

La contraseña del ejemplo corresponde al entorno de desarrollo. Los arranques posteriores con `DB_DDL_AUTO=validate` conservan los datos.

Si ejecutas desde IntelliJ, agrega `JWT_SECRET` en **Run → Edit Configurations → Environment variables**. Como valor, pega solo la línea que devuelve `openssl rand -base64 32`, incluido el `=` final si aparece. Configura `DB_DDL_AUTO=validate` para comprobar una base existente sin recrear sus tablas.

Si Hibernate informa un error al eliminar una clave foránea durante un arranque con `create`, el esquema de destino puede venir de una versión anterior. Para probar desde cero sin perder los datos existentes, crea un esquema nuevo con un usuario administrador de MySQL:

```sql
CREATE DATABASE coworkhub_pruebas CHARACTER SET utf8mb4;
GRANT ALL PRIVILEGES ON coworkhub_pruebas.* TO 'coworkhub'@'localhost';
```

Usa la cuenta de MySQL correspondiente a tu instalación si el usuario o su host difieren. En IntelliJ, configura `DB_URL=jdbc:mysql://localhost:3306/coworkhub_pruebas` y `DB_DDL_AUTO=create` para la primera ejecución. Cuando la carga inicial termine, cambia a `validate` para conservar los datos entre arranques. Para revisar un esquema existente, usa `SHOW CREATE TABLE reservations;` y comprueba las columnas `services_cost` y `total_cost`.

## Ejecución del frontend

El frontend está pendiente. Se servirá desde `src/main/resources/static/` y se abrirá en [http://localhost:8080/](http://localhost:8080/) con el backend en ejecución.

## Swagger y OpenAPI

Swagger UI está en [localhost:8080/doc/swagger-ui.html](http://localhost:8080/doc/swagger-ui.html). El documento OpenAPI está en [localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

## Roles

- **ADMIN** gestiona catálogos, registra miembros, cambia su estado y opera reservas a su nombre.
- **RECEPTIONIST** consulta los catálogos, registra miembros, cambia su estado y opera reservas a su nombre.
- **MEMBER** usa su cuenta para reservar y consultar sus propios datos. Su plan determina las horas mensuales y un estado `SUSPENDED` impide reservar.
- Un miembro sin cuenta recibe asistencia de un empleado para reservar.

## Datos de prueba

Con `DB_DDL_AUTO=create`, Hibernate recrea las tablas y carga `src/main/resources/import.sql` de forma automática. Este modo está destinado a bases desechables porque elimina los datos existentes.

La carga manual de los mismos datos requiere un esquema creado y vacío.

```bash
mysql -h 127.0.0.1 -u coworkhub -p coworkhub < src/main/resources/migration.sql
```

La carga automática y la carga manual son alternativas de inicialización. Ejecutarlas sobre el mismo esquema genera claves duplicadas. Ambos scripts cargan reservas con fechas relativas al día de ejecución.

| Usuario de prueba | Rol |
| --- | --- |
| `admin` | `ADMIN` |
| `recepcion` | `RECEPTIONIST` |
| `ana` | `MEMBER` |

La contraseña de desarrollo de las tres cuentas es `CoworkDemo2026!`. Los scripts contienen los hashes BCrypt. David es un miembro activo sin cuenta y Lucía es una miembro suspendida sin cuenta.

## Probar la API de reservas

El flujo de autenticación en Swagger UI empieza con `POST /auth/login`. El usuario `ana` y la contraseña de prueba permiten obtener un `token`, que se usa en **Authorize** para las rutas protegidas. Swagger UI utiliza el puerto configurado en `SERVER_PORT`.

| Método y ruta | Operación |
| --- | --- |
| `GET /auth/perfil` | Consultar usuario, rol e identificador de miembro autenticado. |
| `POST /api/reservas` | Crear una reserva con `memberId`, `roomId`, `startsAt`, `endsAt` y `attendees`. Crea en estado `PENDING` y devuelve `roomCost`, `servicesCost` y `totalCost`. Acepta `services` como lista opcional de objetos con `serviceId` y `quantity`. Usa hora local de Bogotá, al menos una hora de anticipación y una duración de 30 minutos a 8 horas en bloques de 30 minutos. |
| `GET /api/reservas` | Listar reservas. `memberId` es un filtro opcional. |
| `GET /api/reservas/{id}` | Consultar una reserva por identificador. |
| `POST /api/reservas/{id}/servicios` | Agregar un servicio a una reserva pendiente y consultar el nuevo total. |
| `DELETE /api/reservas/{id}/servicios/{servicioId}` | Quitar un servicio de una reserva pendiente. Responde `200` sin cuerpo. |
| `POST /api/reservas/{id}/confirmar` | Confirmar una reserva pendiente como empleado. |
| `POST /api/reservas/{id}/completar` | Completar una reserva confirmada como empleado. |
| `POST /api/reservas/{id}/cancelar` | Cancelar una reserva pendiente o confirmada y consultar `cancellationFee`. |
| `GET /api/miembros/{id}/saldo?mes=2030-06` | Consultar el saldo mensual en minutos. |

| Método y ruta | Catálogos, miembros y disponibilidad |
| --- | --- |
| `GET /api/{catalogo}` y `GET /api/{catalogo}/{id}` | Listar y consultar sedes, salas, equipamientos, servicios adicionales y planes. |
| `POST /api/{catalogo}`, `PUT /api/{catalogo}/{id}` y `DELETE /api/{catalogo}/{id}` | Crear, actualizar y eliminar catálogos como `ADMIN`. |
| `POST /api/miembros` | Registrar a un miembro y su cuenta en una transacción. Acceso para empleados. |
| `GET /api/miembros` y `GET /api/miembros/{id}` | Listar como empleado y consultar perfiles según titularidad. |
| `PATCH /api/miembros/{id}/estado` | Cambiar el estado a `ACTIVE` o `SUSPENDED` como empleado. |
| `GET /api/disponibilidad` | Buscar salas por `startsAt` y `endsAt`, con filtros opcionales `locationId` y `capacity`. |

Los nombres de catálogo son `sedes`, `salas`, `equipamientos`, `servicios-adicionales` y `planes`.

El token Bearer es un JWT firmado con HS256 y vence en una hora. Mantén la misma clave de firma entre reinicios si quieres que los tokens emitidos sigan siendo válidos hasta su vencimiento. Los miembros pueden operar con sus propios datos. Los empleados pueden operar a nombre de cualquier miembro.

## Avance y evidencias

Consulta el [registro de avance](docs/avance.md) para ver qué está implementado, cómo comprobar cada módulo y qué evidencia existe para los 14 escenarios. La [planificación](docs/planificacion.md) recoge el modelo y el contrato oficiales.
