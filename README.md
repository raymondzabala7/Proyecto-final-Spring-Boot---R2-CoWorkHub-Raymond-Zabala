# CoWorkHub

Aplicación web para gestionar una red de coworking: miembros, salas, planes de membresía y reservas.
Evita reservas duplicadas (incluso con solicitudes simultáneas), controla las horas que consume cada miembro,
aplica una regla uniforme de cobro por cancelación y limita cada rol a lo que le corresponde.

Proyecto final Spring Boot - R2 (módulos 01 a 08).

## Integrantes

- Raymond Zabala (trabajo individual)

## Tecnologías utilizadas

| Capa | Tecnología |
|------|-----------|
| Backend | Java 21, Spring Boot 4.1.x, Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation |
| Seguridad | Spring Security, JWT (HS256, vence en 60 min), contraseñas con BCrypt |
| Base de datos | MySQL 8 (driver `mysql-connector-j`) |
| Documentación | springdoc-openapi (Swagger UI), Actuator |
| Frontend | HTML, CSS y JavaScript (sin frameworks), servido por el mismo Spring Boot |
| Pruebas | JUnit 5 (reglas de costo y cancelación con `Clock` fijo), Postman |

## Requisitos previos

- JDK 21
- Maven 3.9+ (o usar el wrapper del IDE)
- MySQL 8 instalado **o** Docker
- Postman/Insomnia o curl (opcional, para probar la API)

## Instalación

```bash
git clone https://github.com/raymondzabala7/Proyecto-final-Spring-Boot---R2-CoWorkHub-Raymond-Zabala.git
cd Proyecto-final-Spring-Boot---R2-CoWorkHub-Raymond-Zabala
mvn clean install -DskipTests
```

## Preparar MySQL

### Opción A: MySQL instalado

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'coworkhub'@'%' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'%';
FLUSH PRIVILEGES;
```

### Opción B: Docker

```bash
docker run -d --name coworkhub-mysql -e MYSQL_DATABASE=coworkhub -e MYSQL_USER=coworkhub -e MYSQL_PASSWORD=coworkhub -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -v coworkhub-datos:/var/lib/mysql mysql:8.4
```

o con `docker compose up -d`. Espera a que `docker logs coworkhub-mysql` muestre `ready for connections`.
Si el puerto 3306 está ocupado usa `-p 3307:3306` y define `DB_URL=jdbc:mysql://localhost:3307/coworkhub`.

### Datos de prueba

Con `spring.jpa.hibernate.ddl-auto=create`, cada arranque recrea las tablas y Hibernate ejecuta
`src/main/resources/import.sql` (sedes, salas, equipamiento, servicios, planes, miembros, usuarios y 15 reservas).
`src/main/resources/migration.sql` es una copia del mismo script para cargar los datos a mano si hiciera falta.
Las fechas de las reservas se calculan con `CURDATE()`, así que siempre quedan relativas a hoy.

## Configuración mediante variables de entorno

Todas son opcionales; los valores por defecto sirven para desarrollo.

| Variable | Por defecto | Descripción |
|----------|-------------|-------------|
| `DB_URL` | `jdbc:mysql://localhost:3306/coworkhub` | URL JDBC |
| `DB_USER` | `coworkhub` | Usuario de MySQL |
| `DB_PASSWORD` | `coworkhub` | Contraseña de MySQL |
| `JWT_SECRET` | valor de desarrollo | Secreto HS256, mínimo 32 caracteres (la app no arranca si es más corto) |
| `JWT_EXPIRATION_MINUTES` | `60` | Vigencia del token |

## Ejecución

Backend y frontend arrancan juntos: el frontend (`src/main/resources/static`) lo sirve Spring Boot.

```bash
mvn spring-boot:run
```

- Aplicación web: <http://localhost:8080/>
- Swagger UI: <http://localhost:8080/doc/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- Salud: <http://localhost:8080/actuator/health>

Si prefieres abrir el frontend desde otro servidor (por ejemplo Live Server), define `window.API_BASE = 'http://localhost:8080'`
antes de cargar `js/api.js`; el backend ya acepta CORS en desarrollo.

Pruebas unitarias: `mvn test`.

Exportar la documentación: con la app corriendo,
`curl http://localhost:8080/v3/api-docs -o docs/openapi.json`.

## Usuarios de prueba

| Usuario | Contraseña | Rol |
|---------|-----------|-----|
| `admin` | `admin123` | ADMIN |
| `recepcion` | `recep123` | RECEPTIONIST |
| `ana` | `ana12345` | MEMBER (miembro 1, plan Standard) |
| `luis` | `luis12345` | MEMBER (miembro 2, plan Basic) |

## Roles

| Rol | Qué puede hacer |
|-----|-----------------|
| `ADMIN` | Todo. Es el único que crea, modifica o elimina catálogos. |
| `RECEPTIONIST` | Gestiona los miembros y todas las reservas. |
| `MEMBER` | Consulta catálogos y disponibilidad. Crea, ve, modifica y cancela solo sus reservas, y ve solo su consumo. |

Los permisos se aplican con `@PreAuthorize`; el acceso del `MEMBER` a lo suyo se verifica con el bean `AccessChecker`.

## Reglas de negocio destacadas

- **RN-01** Sin cruces de horario: se bloquea la fila de la sala (`PESSIMISTIC_WRITE`) antes de verificar el cruce, de modo que dos solicitudes simultáneas se serializan (una `201`, la otra `409`).
- **RN-07** Las horas incluidas en el plan no se cobran; las excedentes valen `hourlyRate × (1 − overageDiscount)`.
- **RN-08** Cancelación: ≥ 24 h sin cargo; entre 24 h y 2 h, 50 % del costo de la sala; con menos de 2 h o ya iniciada, `409`.
- Todo error responde `{"error": "...", "codigo": "RN-01", "timestamp": "..."}`.

## Probar la concurrencia (escenario 13)

Con el token de un ADMIN en `$TOKEN` y una franja libre, lanza dos peticiones a la vez:

```bash
BODY='{"roomId":3,"memberId":3,"startTime":"2030-01-15T10:00:00","endTime":"2030-01-15T11:00:00","attendees":2}'
for i in 1 2; do curl -s -o /dev/null -w "%{http_code}\n" -X POST localhost:8080/api/reservas \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d "$BODY" & done; wait
```

Cambia la fecha por una futura. Resultado esperado: un `201` y un `409`.

## Colección Postman

Importa `postman/CoWorkHub.postman_collection.json`. Ejecuta primero «00 Login». Los escenarios 6 y 7 (cancelar con ~5 h y ~1 h)
dependen de la hora actual: crea una reserva que empiece en ese margen, guarda su id en las variables `id5h` e `id1h`,
o consulta `PricingRulesTest`, que los verifica con un reloj fijo.

## Evidencias de funcionamiento

Guarda las capturas en `docs/evidencias/` y enlázalas aquí:

- [ ] Swagger UI con el botón Authorize
- [ ] Login y vista de reservas en el frontend
- [ ] Colección Postman con los 14 escenarios en verde
- [ ] `mvn test` en verde

## Estructura

```
src/main/java/com/coworkhub
├── config/          # Clock, PasswordEncoder, seguridad, OpenAPI
├── security/        # JWT, AccessChecker, handlers 401/403
├── persistence/     # entity + repository (JPA)
├── business/        # dto, service (interfaz + impl), exception, rules, mapper
└── presentation/    # controller, advice (@RestControllerAdvice), doc
src/main/resources/  # application.properties, import.sql, migration.sql, static/ (frontend)
```
