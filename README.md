# ESUCAR · Tutor API

**Versión 0.3.0 — integración académica**  
Backend desarrollado por Hugo León y Ana Farmer para DSY1105.

Backend de apoyo a la asignación de profesores guía. Desarrollado por Hugo León y Ana Farmer para DSY1105 con Java 17, Spring Boot 4.2, Spring Data JPA y PostgreSQL en Supabase.

Permite registrar usuarios, iniciar sesión, editar una cuenta, cambiar o recuperar la contraseña, administrar cuatro roles, recomendar profesores por especialidad, asignar/reasignar docentes, gestionar entregas y revisiones, enviar mensajes y guardar avisos para la aplicación móvil.

## Cambios de la versión 0.3.0

- Roles: estudiante, profesor de asignatura, profesor ayudante y coordinador académico.
- Especialidades: violencia intrafamiliar, legislación, seguridad comunitaria e investigación policial.
- Entregas con borrador, envío, revisión, correcciones y aprobación.
- Mensajes entre coordinación y docentes, avisos persistentes y registro de dispositivos para Firebase Cloud Messaging.
- Migración [sql/04_examen_academico.sql](sql/04_examen_academico.sql) aplicada en Supabase.
- Swagger disponible en `/swagger-ui/index.html` y `/v3/api-docs`.

## Para Ana: qué conectar primero

El contrato completo está en [docs/INTEGRACION_ANA.md](docs/INTEGRACION_ANA.md). Las solicitudes de ejemplo están en [pruebas-cuenta.http](pruebas-cuenta.http).

| Pantalla | Endpoint | Sesión |
|---|---|---|
| Mi perfil | `GET /api/usuarios/mi-perfil` | Bearer |
| Editar nombre/correo | `PUT /api/usuarios/mi-perfil` | Bearer |
| Cambiar contraseña | `PUT /api/auth/password` | Bearer |
| Olvidé mi contraseña | `POST /api/auth/recuperar-password` | Pública |
| Ingresar código y nueva clave | `POST /api/auth/restablecer-password` | Pública |
| Cerrar sesión | `POST /api/auth/logout` | Bearer |

Cambiar el correo o la contraseña invalida las sesiones de la cuenta: el frontend debe borrar su token y volver al login. Editar solamente el nombre conserva la sesión. El rol no se puede modificar desde el formulario.

## Requisitos

- JDK 17 o superior; el proyecto compila para Java 17.
- Maven Wrapper incluido: `mvnw.cmd` en Windows y `./mvnw` en Linux/macOS.
- PostgreSQL con las tablas del proyecto para la ejecución normal.
- La recuperación está simulada por defecto: no requiere SMTP, acceso a los dominios ni activar perfiles.
- Las pruebas automáticas utilizan H2 y correo simulado: **no requieren Supabase ni SMTP real**.

## Ejecutar localmente

Configura las variables en **IntelliJ → Run → Edit Configurations → Environment variables**, en la terminal o en Render. `.env.example` es una plantilla; Spring Boot no la carga automáticamente.

| Variable | Obligatoria | Ejemplo / valor predeterminado |
|---|---|---|
| `DB_URL` | Sí | `jdbc:postgresql://HOST_POOLER:5432/postgres?sslmode=require` |
| `DB_USER` | Sí | Usuario exacto de Session pooler |
| `DB_PASSWORD` | Sí | Contraseña de PostgreSQL |
| `PORT` | No | `8080` |
| `PASSWORD_RESET_DELIVERY` | No | `simulation` por defecto; `smtp` solo si se quiere correo real |
| `MAIL_ENABLED` | Solo SMTP | `false`; no afecta a la simulación por defecto |
| `MAIL_FROM` | Para correo | Remitente autorizado por el servidor SMTP |
| `MAIL_HOST` | Para correo | `localhost` |
| `MAIL_PORT` | Para correo | `1025` |
| `MAIL_USERNAME` | Según proveedor | Vacío |
| `MAIL_PASSWORD` | Según proveedor | Vacío |
| `MAIL_SMTP_AUTH` | Según proveedor | `false` |
| `MAIL_STARTTLS` | Según proveedor | `false`; SMTP real habitualmente requiere `true` |
| `MAIL_SSL` | Según proveedor | `false`; usar según las instrucciones del proveedor |

Ejemplo en PowerShell; reemplaza los marcadores localmente:

```powershell
$env:JAVA_HOME='C:
utaajdk-17'
$env:DB_URL='jdbc:postgresql://HOST_POOLER:5432/postgres?sslmode=require'
$env:DB_USER='USUARIO_POOLER'
$env:DB_PASSWORD='CONTRASEÑA_LOCAL'
.\mvnw.cmd spring-boot:run
```

En Linux/macOS usa `export NOMBRE='valor'` y `./mvnw spring-boot:run`.

Comprobación: `GET http://localhost:8080/api/estado` debe responder `Backend ESUCAR funcionando`.

### Tablas

Hibernate usa `ddl-auto=validate`: comprueba la estructura sin modificarla. En una base nueva, ejecuta en orden:

1. [sql/01_crear_usuarios.sql](sql/01_crear_usuarios.sql).
2. [sql/02_crear_profesores.sql](sql/02_crear_profesores.sql).
3. [sql/03_crear_asignaciones.sql](sql/03_crear_asignaciones.sql).

Si las tablas ya existen, no vuelvas a crearlas ni las borres. **Esta actualización de perfil y contraseñas no necesita migraciones nuevas.** Los códigos de recuperación son temporales en memoria.

## Pruebas JUnit y cobertura

Desde la raíz de `tutor-api`:

```powershell
.\mvnw.cmd clean verify
```

No configures `spring.profiles.active=test` en producción. Las pruebas de contexto seleccionan ese perfil por anotación y utilizan una base H2 temporal. Las pruebas de integración simulan el transporte SMTP; no envían mensajes reales.

Resultados generados:

- `target/surefire-reports/`: resultados JUnit.
- `target/site/jacoco/index.html`: cobertura visual.
- `target/site/jacoco/jacoco.csv`: cobertura por clase.
- `target/tutor-api-0.0.1-SNAPSHOT.jar`: aplicación empaquetada.

La suite cubre registro, roles, hashes BCrypt, login, expiración, edición de perfil, duplicados, cambio y recuperación de contraseña, revocación de sesiones, validaciones HTTP, perfiles y asignaciones. Ver [docs/RESULTADOS_PRUEBAS.md](docs/RESULTADOS_PRUEBAS.md) para los resultados de la entrega.

Las pruebas unitarias usan Mockito; las de integración ejercitan controladores, validación, servicios, JPA y H2 mediante MockMvc. No equivalen a una prueba contra el SMTP del proveedor o contra Supabase en producción.

## Autenticación

```http
Authorization: Bearer TOKEN_DEL_LOGIN
```

El token es **opaco, generado con UUID; no es JWT**. Las sesiones duran dos horas, permanecen en memoria y se pierden al reiniciar. Este diseño está pensado para una instancia del backend; varias instancias requerirían un almacén de sesiones compartido.

Las contraseñas se guardan como hashes BCrypt. No aparecen en respuestas. Se permiten entre 8 y 64 caracteres y hasta 72 bytes UTF-8, límite de BCrypt; no se recortan los espacios de la contraseña.

## Registro y login

### Crear cuenta

`POST /api/auth/registro` → **201**

```json
{
  "nombre": "Ana Farmer",
  "correo": "ana@profesor.esucar.cl",
  "password": "ClaveDemo123"
}
```

Dominios admitidos: `@alumno.esucar.cl` → `ESTUDIANTE`; `@profesor.esucar.cl` → `PROFESOR`. Se valida el formato/dominio, no la existencia institucional del buzón. No se puede registrar un correo repetido (**409**). Crear la cuenta no inicia sesión automáticamente.

### Iniciar sesión

`POST /api/auth/login` → **200**

```json
{"correo":"ana@profesor.esucar.cl","password":"ClaveDemo123"}
```

```json
{
  "token": "UUID_GENERADO",
  "usuario": {
    "id": 1,
    "nombre": "Ana Farmer",
    "correo": "ana@profesor.esucar.cl",
    "rol": "PROFESOR"
  }
}
```

Credenciales incorrectas → **401** con el mismo mensaje para correo inexistente o contraseña incorrecta.

## Editar perfil de cuenta

`GET /api/usuarios/mi-perfil` y `GET /api/auth/yo` devuelven la cuenta conectada.

`PUT /api/usuarios/mi-perfil` → **200**. Requiere Bearer:

```json
{"nombre":"Ana Farmer Actualizada","correo":"ana.nueva@profesor.esucar.cl"}
```

- `nombre`: obligatorio, no vacío, hasta 150 caracteres.
- `correo`: opcional; si se omite o se envía `null`, conserva el actual. Si se envía, debe pertenecer al mismo rol y admitir hasta 250 caracteres.
- El ID y el rol se conservan; no son campos editables.
- Correo duplicado → **409**; cambio de dominio a otro rol → **400**.
- Cambiar correo revoca todas las sesiones. La respuesta 200 contiene el correo nuevo y el frontend debe solicitar un nuevo login.
- Las especialidades y cupos se editan por su endpoint independiente: `PUT /api/profesores/mi-perfil`.

## Cambiar contraseña con sesión

`PUT /api/auth/password` → **200**. Requiere Bearer:

```json
{"passwordActual":"ClaveDemo123","passwordNueva":"NuevaClave456"}
```

```json
{"mensaje":"Contraseña actualizada. Inicia sesión nuevamente"}
```

Contraseña actual incorrecta o reutilización de la misma clave → **400**. Al cambiarla se guarda otro hash BCrypt y se revocan todas las sesiones. Ningún endpoint devuelve hashes ni contraseñas.


## Recuperación simulada por defecto

Este proyecto usa cuentas ficticias. La recuperación devuelve un código válido en la propia API para que Android lo muestre. **No hace falta activar `demo`, configurar SMTP ni acceder a los dominios.**

### 1. Pedir código

`POST /api/auth/recuperar-password`, sin Authorization:

```json
{"correo":"ana@profesor.esucar.cl"}
```

Para una cuenta registrada responde **200**:

```json
{
  "mensaje": "SIMULACIÓN: usa el código de prueba mostrado en la app",
  "codigoSimulado": "CODIGO_ALEATORIO_DE_43_CARACTERES",
  "venceEn": "2026-12-14T19:00:00Z"
}
```

La app muestra `codigoSimulado` con el título **Código de prueba** y un botón **Copiar**, o lo precarga en el formulario. No se genera ni se hardcodea el código en Android.

El código dura 15 minutos y se consume al usarlo. Hay un plazo de 60 segundos entre reenvíos. Una solicitud repetida dentro de ese plazo puede responder solo `mensaje`: conservar el primer código o esperar para pedir otro. Una cuenta no registrada tampoco genera código.

En memoria solo se guarda SHA-256 del código. Los códigos se pierden al reiniciar y quedan invalidados si cambia previamente el correo o la contraseña de la cuenta.

### 2. Confirmar código y clave nueva

`POST /api/auth/restablecer-password`, sin Authorization:

```json
{"token":"CODIGO_SIMULADO_RECIBIDO","passwordNueva":"NuevaClave456"}
```

Aquí `token` es el código de recuperación, no el Bearer del login. Un éxito devuelve **200**, guarda el nuevo hash BCrypt y revoca las sesiones. Android debe volver al login. Código vencido, usado o inválido → **400**.

Esta es una simulación académica: mostrar el código no comprueba la identidad del solicitante. Las cuentas deben ser ficticias. El resto del sistema (registro, login, roles, profesores, cupos y asignaciones) funciona igual.

### Alternativa opcional: correo SMTP

El transporte SMTP se conserva por si se necesita más adelante, pero está fuera del flujo por defecto. Para usarlo explícitamente:

```text
PASSWORD_RESET_DELIVERY=smtp
MAIL_ENABLED=true
MAIL_FROM=REMITENTE_AUTORIZADO
MAIL_HOST=HOST_SMTP
MAIL_PORT=587
MAIL_SMTP_AUTH=true
MAIL_STARTTLS=true
MAIL_USERNAME=USUARIO_SMTP
MAIL_PASSWORD=CLAVE_SMTP
```

En SMTP no se devuelve `codigoSimulado`; se envía por correo y se responde un mensaje genérico. Si falta configuración, responde 503. Se requieren destinatarios accesibles o un buzón local de pruebas. No se comprobó un proveedor SMTP real en esta entrega.

## Cerrar sesión

`POST /api/auth/logout`, sin cuerpo, con Bearer → **200**:

```json
{"mensaje":"Sesión cerrada"}
```

Revoca solamente el token enviado. El cambio/restablecimiento de clave y el cambio de correo revocan todas las sesiones de la cuenta.

## Profesores y asignaciones existentes

| Método | Ruta | Uso |
|---|---|---|
| GET | `/api/temas` | Temas admitidos |
| GET | `/api/profesores` | Profesores configurados |
| PUT | `/api/profesores/mi-perfil` | Tres especialidades distintas y cupos; solo profesor con Bearer |
| GET | `/api/coincidencias?tema=...&excluidos=1,2` | Coincidencias ordenadas; excluye profesores sin cupos |
| POST | `/api/asignaciones` | Aceptar profesor; alumno con Bearer; cuerpo `profesorId`, `tema` |
| GET | `/api/asignaciones/mi-profesor` | Consultar asignación del alumno |

Afinidad: principal 100, secundaria 75, terciaria 50 y general 25 puntos. No es una probabilidad estadística. La aceptación guarda la relación y descuenta un cupo en una transacción con bloqueo de escritura. Un alumno ya asignado o un profesor sin cupos produce **409**.

## Errores para el frontend

```json
{
  "status": 400,
  "mensaje": "Revisa los campos enviados",
  "campos": {"nombre":"El nombre es obligatorio"}
}
```

| Estado | Acción de la app |
|---|---|
| 400 | Mostrar `mensaje` y errores de `campos` |
| 401 | Credenciales/sesión inválidas; pedir login si era una operación protegida |
| 403 | No tiene el rol permitido |
| 404 | Recurso inexistente; en mi-profesor también significa aún no asignado |
| 409 | Correo/asignación duplicados o cupos agotados |
| 503 | Solo si se seleccionó SMTP y no se configuró |

Las excepciones de negocio y validación usan ese formato. Otros errores no controlados pueden usar la respuesta estándar de Spring: el frontend debe tener un mensaje de respaldo.

## Arquitectura

```mermaid
flowchart LR
    A[Android] --> B[Controller + DTO validado]
    B --> C[Service]
    C --> D[Repository JPA]
    D --> E[(PostgreSQL)]
    C --> F[Sesiones y códigos temporales]
    C --> G[SMTP]
```

`Usuario` guarda nombre, correo, hash y rol. `PerfilProfesor` usa la misma cuenta como clave. `Asignacion` relaciona un alumno y un profesor. Los DTO de respuesta excluyen los hashes. `Clock` y el transporte de correo son dependencias reemplazables para probar vencimientos y entregas sin esperar ni enviar mensajes.

## Publicación

Construcción: `./mvnw clean package`. Ejecución: `java -jar target/tutor-api-0.0.1-SNAPSHOT.jar`. Render puede suministrar `PORT`; configura también las variables DB y SMTP. La app Android debe utilizar la URL HTTPS del backend, nunca las credenciales PostgreSQL.

En emulador Android Studio, el servidor local del computador se consulta con `http://10.0.2.2:8080/`; en teléfono usa la IP del computador o la URL HTTPS desplegada.

No se configuró ni verificó un SMTP real en esta entrega y no se modificaron datos de Supabase. Las sesiones/códigos siguen en memoria; para varias instancias o revocación duradera se necesita un almacén compartido. Este backend todavía no sincroniza borradores, hitos ni revisiones académicas de la app anterior.

## Referencias

- [Correo en Spring Boot](https://docs.spring.io/spring-boot/reference/io/email.html).
- [MockMvc](https://docs.spring.io/spring-framework/reference/testing/mockmvc.html).
- [Mailpit en Docker](https://mailpit.axllent.org/docs/install/docker/).

## Swagger / OpenAPI

- Interfaz local: http://localhost:8080/swagger-ui/index.html
- Contrato JSON: http://localhost:8080/v3/api-docs
- En Render: usar el dominio del backend con las mismas rutas.

1. Reiniciar el backend actualizado.
2. Abrir Swagger y ejecutar POST /api/auth/login con una cuenta registrada.
3. Copiar el campo token de la respuesta.
4. Pulsar Authorize y pegar solo el token, sin escribir Bearer.
5. Probar las rutas protegidas con Try it out / Execute.

El token es opaco, no JWT. Registro, login y recuperación no requieren Authorize.
Cambiar contraseña o correo revoca la sesión: volver a iniciar sesión y actualizar Authorize.
La documentación se genera con springdoc-openapi 2.8.6 para Spring Boot 3.4.5.

## Desplegar en Render

El Dockerfile compila con Java 17, ejecuta las pruebas y genera la imagen de ejecución.
La conexión PostgreSQL se configura al arrancar; no se incorporan credenciales a la imagen.

1. Subir Dockerfile, .dockerignore y render.yaml al repositorio.
2. En Render crear Web Service desde este repo (rama master), runtime Docker, plan Free.
3. Root Directory vacío, Dockerfile Path ./Dockerfile, Health Check Path /api/estado.
4. Configurar DB_URL (JDBC del session pooler de Supabase, con sslmode=require), DB_USER y DB_PASSWORD.
5. PASSWORD_RESET_DELIVERY=simulation. No hace falta configurar perfiles ni correo.
6. Render entrega PORT automáticamente; application.properties ya usa esa variable.
7. Desplegar y comprobar /api/estado y /swagger-ui/index.html en la URL asignada.

Alternativa: crear Blueprint usando render.yaml y completar las tres variables de base de datos.
No subir contraseñas al repositorio.
