# Tutor Virtual ESUCAR (v3)

Aplicación móvil Android que acompaña a los estudiantes de la Escuela de Suboficiales de Carabineros (ESUCAR) durante su Trabajo de Título: anteproyecto, Trabajo de Título I y Trabajo de Título II.

- **Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles (Duoc UC)
- **Integrantes:** Ana Farmer (app móvil) y Hugo León (backend y base de datos)
- **Docente:** Juan Azocar

## Funcionalidades

**App móvil (Kotlin, Jetpack Compose, Material 3, MVVM)**

- Registro e inicio de sesión contra el backend propio, con validación de correo institucional (`@alumno.esucar.cl` / `@profesor.esucar.cl`) y contraseña.
- Copia local del usuario en Room para entrar sin conexión.
- Cuadernos por asignatura (Anteproyecto, Trabajo de Título I y II), con estados: en desarrollo, enviado a evaluación y evaluado.
- Subida de versiones del informe (Word o PDF), historial y código para trabajar en grupo.
- Observaciones del profesor por página y párrafo, positivas o por corregir, y evaluación con nota.
- Búsqueda de profesor guía por tema: el servidor recomienda profesores según sus especialidades y el estudiante acepta uno.
- Perfil del profesor: tres especialidades y cupos disponibles.
- Generación de citas APA 7 a partir de un DOI con la API pública de Crossref, y citas guardadas en el teléfono.
- Recursos nativos: cámara, galería, selector de archivos, notificaciones y compartir.
- Manejo de errores con mensajes en pantalla (sin conexión, sesión vencida, datos inválidos, conflicto, error del servidor).

**Backend (Spring Boot + Supabase PostgreSQL)**

- Usuarios con contraseña cifrada (BCrypt) y cuatro roles: Estudiante, Profesor, Ayudante y Coordinador.
- Perfiles de profesor, coincidencias por tema y asignación de profesor guía.
- Editar perfil, cambiar, recuperar y restablecer contraseña, y cerrar sesión.
- Entregas, mensajes y avisos académicos.

## Almacenamiento

| Dónde | Qué se guarda |
|---|---|
| **Local (Room, en el teléfono)** | Cuadernos, versiones y archivos, observaciones, notas, historial, citas APA y copia del usuario |
| **Local (DataStore)** | Sesión activa y token |
| **Externo (Supabase, mediante nuestra API)** | Usuarios, perfiles de profesor, asignaciones, entregas, mensajes y avisos |
| **API externa (Crossref)** | Solo se consulta; no guarda datos |

## Endpoints

**Propios** (base: `https://esucar-tutor-api-production.up.railway.app/`, documentación en `/swagger-ui.html`)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/registro` | Registro |
| POST | `/api/auth/login` | Inicio de sesión (devuelve token) |
| GET | `/api/auth/yo` | Usuario de la sesión |
| GET | `/api/temas` | Temas de investigación |
| GET | `/api/profesores` | Profesores con perfil |
| GET | `/api/coincidencias?tema=` | Profesores recomendados |
| POST | `/api/asignaciones` | Aceptar profesor guía |
| GET | `/api/asignaciones/mi-profesor` | Profesor guía asignado |
| PUT | `/api/profesores/mi-perfil` | Especialidades y cupos |
| GET / PUT | `/api/usuarios/mi-perfil` | Ver y editar perfil |
| PUT | `/api/auth/password` | Cambiar contraseña |
| POST | `/api/auth/recuperar-password` y `/api/auth/restablecer-password` | Recuperar contraseña |
| POST | `/api/auth/logout` | Cerrar sesión |
| GET / POST / PUT / DELETE | `/api/academico/entregas` | Entregas académicas |

Las rutas privadas usan el encabezado `Authorization: Bearer <token>`.

**Externo**

| Método | Ruta | Uso |
|---|---|---|
| GET | `https://api.crossref.org/works/{doi}` | Datos del artículo para armar la cita APA |

## Cómo ejecutar

1. Abrir la carpeta `app-movil` con Android Studio y sincronizar Gradle.
2. Ejecutar el módulo `app` en un emulador o teléfono con Android 7.0 (API 24) o superior.
3. La app usa el backend publicado en Railway. Para usar el backend local, cambiar `URL_BASE` en `data/remote/RetrofitClient.kt` a `http://10.0.2.2:8080/` y ejecutar en la raíz del repositorio:

```powershell
.\mvnw.cmd spring-boot:run
```

El backend necesita las variables de entorno `DB_URL`, `DB_USER` y `DB_PASSWORD` (ver el README de la raíz).

**Cuentas de prueba:** profesores como `felipe.rojas@profesor.esucar.cl`, listados en `docs/CUENTAS_INICIALES.csv`. Los estudiantes se registran desde la app con un correo `@alumno.esucar.cl`.

## Pruebas unitarias

Carpeta `app/src/test`. Usan JUnit y MockK para simular la API, sin necesidad de internet ni servidor.

- `ApiAuthRepositoryTest`: registro, login, roles, errores 401, 409 y 500, y respaldo local sin conexión.
- `ProfesorGuiaRepositoryTest`: temas, coincidencias, asignación con token y mensajes de error.
- `CitaRepositoryTest`: formato APA, DOI inválido, errores de Crossref y guardado en Room.
- `ProfesorGuiaViewModelTest`: validación del perfil del profesor.
- `ValidadoresTest` y otras: validaciones de formularios.

Ejecutar en Android Studio: clic derecho en la carpeta de pruebas → **Run Tests with Coverage**.

## APK firmado

- **APK:** `app-movil/app/release/app-release.apk`
- **Llave:** `app-movil/keystore/esucar.jks` (alias `esucar`)
- **Configuración:** bloque `signingConfigs` en `app/build.gradle.kts`

Se generó en Android Studio con **Build → Generate Signed App Bundle or APK → APK**, creando el archivo `.jks` y eligiendo la variante `release`. La firma identifica al autor de la app y permite instalarla y actualizarla en dispositivos reales. En un proyecto real, las contraseñas de la llave se guardan fuera del repositorio.

## Trabajo colaborativo

- **Ana Farmer (`anfar24`)**: app móvil v3, Room, integración con Retrofit, login y registro con el backend, profesor guía, cita APA con Crossref, pruebas unitarias de la app y APK firmado. Rama `app-movil`.
- **Hugo León (`hleonCLduoc`)**: backend Spring Boot, base de datos Supabase, roles, recuperación de contraseña, entregas, despliegue en Railway y pruebas del backend. Rama `master`.

Planificación de tareas en Trello. El historial de commits por persona se ve en GitHub, en la pestaña **Commits** de cada rama.

Tablero Trello: https://trello.com/b/FyC3YLBo/esucar-tutor-virtual
