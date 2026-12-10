# CoWorkHub

Aplicación web para gestionar sedes, salas, equipamientos, servicios adicionales, planes, miembros y reservas de una red de coworking.

## Requisitos

- Java 21 y Maven.
- MySQL 8, instalado localmente o ejecutado en Docker.
- Spring Boot 4.1 y Swagger UI mediante springdoc. El frontend utilizará HTML, CSS y JavaScript.

## Preparar MySQL

Con MySQL instalado, abrí una sesión con un usuario administrador y ejecutá estas sentencias para crear una base de desarrollo:

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4;
CREATE USER 'coworkhub'@'localhost' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'localhost';
```

Para usar Docker:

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

Esperá el mensaje `ready for connections`. Si el puerto 3306 está ocupado, publicá el 3307 y ajustá `DB_URL`.

## Configuración

| Variable | Valor predeterminado | Uso |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/coworkhub` | URL JDBC. |
| `DB_USER` | `coworkhub` | Usuario de MySQL. |
| `DB_PASSWORD` | Obligatoria | Contraseña de MySQL. |
| `DB_DDL_AUTO` | `validate` | Usá `create` en una base de prueba desechable para recrear las tablas y cargar `import.sql`. |

## Ejecutar

Desde el directorio del proyecto, con MySQL disponible:

```bash
DB_PASSWORD=coworkhub DB_DDL_AUTO=create mvn spring-boot:run
```

Swagger UI queda previsto en [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html). El documento OpenAPI se servirá en [localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

## Roles

- **ADMIN** y **RECEPTIONIST** son empleados. Pueden registrar miembros y reservar a su nombre.
- **MEMBER** usa su cuenta para reservar y consultar sus propios datos. Su plan determina las horas mensuales y un estado `SUSPENDED` impide reservar.
- Un miembro sin cuenta recibe asistencia de un empleado para reservar.

## Datos de prueba

Con `DB_DDL_AUTO=create`, Hibernate recrea las tablas y carga `src/main/resources/import.sql` de forma automática. Usá una base desechable porque esta opción elimina los datos existentes.

Si ya tenés el esquema creado y vacío, podés cargar los mismos datos manualmente:

```bash
mysql -h 127.0.0.1 -u coworkhub -p coworkhub < src/main/resources/migration.sql
```

Elegí un solo método de inicialización para evitar duplicar las claves de las filas. Ambos scripts cargan reservas con fechas relativas al día de ejecución.

| Usuario de prueba | Rol |
| --- | --- |
| `admin` | `ADMIN` |
| `recepcion` | `RECEPTIONIST` |
| `ana` | `MEMBER` |

La contraseña de desarrollo de las tres cuentas es `CoworkDemo2026!`. Los scripts contienen los hashes BCrypt. David es un miembro activo sin cuenta y Lucía es una miembro suspendida sin cuenta.

## Estado de la entrega

El modelo JPA y los datos de prueba cubren catálogos, miembros, cuentas y reservas. La [planificación](docs/planificacion.md) documenta los supuestos adoptados mientras faltan las tablas del enunciado. Están pendientes las API, la autenticación, el frontend, la colección y la exportación de OpenAPI.
