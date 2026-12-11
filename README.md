# CoWorkHub

Aplicación web para gestionar sedes, salas, equipamientos, servicios adicionales, planes, miembros y reservas de una red de coworking.

## Requisitos

- Java 21 y Maven.
- MySQL 8, instalado localmente o ejecutado en Docker.
- Spring Boot 4.1 y Swagger UI mediante springdoc. El frontend utilizará HTML, CSS y JavaScript.

## Preparar MySQL

La creación de una base local de desarrollo requiere una sesión de MySQL con permisos de administración.

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4;
CREATE USER 'coworkhub'@'localhost' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'localhost';
```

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

## Configuración

| Variable | Valor predeterminado | Uso |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/coworkhub` | URL JDBC. |
| `DB_USER` | `coworkhub` | Usuario de MySQL. |
| `DB_PASSWORD` | Obligatoria | Contraseña de MySQL. |
| `DB_DDL_AUTO` | `validate` | El modo `create` recrea las tablas y carga `import.sql` en una base de prueba desechable. |

## Ejecutar

Desde el directorio del proyecto, con MySQL disponible:

```bash
DB_PASSWORD=coworkhub DB_DDL_AUTO=create mvn spring-boot:run
```

Swagger UI está en [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html). El documento OpenAPI está en [localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

## Roles

- **ADMIN** y **RECEPTIONIST** son empleados. Pueden registrar miembros y reservar a su nombre.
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

El flujo de autenticación en Swagger UI empieza con `POST /api/auth/login`. El usuario `ana` y la contraseña de prueba permiten obtener un `token`, que se usa en **Authorize** para las rutas protegidas. Swagger UI utiliza el puerto configurado en `SERVER_PORT`.

| Método y ruta | Operación |
| --- | --- |
| `GET /api/auth/me` | Consultar la cuenta autenticada. |
| `POST /api/reservas` | Crear una reserva con `memberId`, `roomId`, `startsAt` y `endsAt`. Las fechas deben ser futuras, en hora local de Bogotá y con precisión de minutos. |
| `GET /api/reservas` | Listar reservas. `memberId` es un filtro opcional. |
| `GET /api/reservas/{id}` | Consultar una reserva por identificador. |
| `POST /api/reservas/{id}/cancelar` | Cancelar una reserva. |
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

El token Bearer es opaco, vence en una hora y se conserva en memoria mientras la aplicación está activa. Los miembros pueden operar con sus propios datos. Los empleados pueden operar a nombre de cualquier miembro.

## Estado de la entrega

El modelo JPA y los datos de prueba cubren catálogos, miembros, cuentas y reservas. La [planificación](docs/planificacion.md) documenta los supuestos adoptados mientras faltan las tablas del enunciado. Están implementadas las rutas de autenticación, reservas, saldo, catálogos, miembros y disponibilidad. Quedan pendientes el frontend, la colección y la exportación de OpenAPI.
