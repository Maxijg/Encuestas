# Arquitectura

Aplicación para crear encuestas anónimas, compartirlas con un link y descargar las respuestas en CSV.
El *por qué* de cada decisión está en [decisiones.md](decisiones.md); acá se describe *cómo* funciona.

## Vista general

```
                    ┌────────────────────────────┐
  Persona que       │ Netlify: React SPA (Vite)  │      Admin (cuenta de Google
  responde ───────► │  /e/:slug   (público)      │ ◄─── incluida en ADMIN_EMAILS)
  (anónima)         │  /admin/... (con login)    │
                    └─────────────┬──────────────┘
                                  │ HTTPS + JSON
                                  │ (admin: Authorization: Bearer <JWT>)
                    ┌─────────────▼──────────────┐       ┌──────────────────────┐
                    │ Render: Javalin (Docker)   │──────►│ Google: verifica el  │
                    │  org.servidor  (HTTP)      │       │ ID token del login   │
                    │  org.servicio  (negocio)   │       └──────────────────────┘
                    │  org.modelo    (dominio)   │
                    │  org.persistencia (SQL)    │
                    └─────────────┬──────────────┘
                                  │ JDBC + SSL (HikariCP, Flyway)
                    ┌─────────────▼──────────────┐
                    │ Neon: Postgres             │
                    └────────────────────────────┘
```

## Backend (`Encuesta/`)

Java 17, Javalin 6, Gradle. Paquetes:

| Paquete | Responsabilidad | Clases principales |
|---|---|---|
| `org` | Arranque: lee la configuración y arma todas las piezas | `Main` |
| `org.config` | Variables de entorno, entornos y conexión | `Configuracion`, `Entorno`, `ConexionDb` |
| `org.modelo` | Dominio: preguntas y su validación, encuestas, envíos | `Pregunta` y sus subclases, `Encuesta`, `Envio`, `Respuesta`, `ValorRespuesta`, `FabricaDePreguntas` |
| `org.modelo.reglas` | Reglas de validación de las abiertas | `ReglasPregunta`, `ValidadorFormato` |
| `org.servicio` | Reglas de negocio (estados, exportación), sin HTTP | `ServicioEncuestas`, `ErrorDeNegocio`, `GeneradorDeSlug` |
| `org.persistencia` | Acceso a Postgres | `BaseDeDatos`, `RepositorioEncuestas(Postgres)`, `LectorDeEnvios(Postgres)` |
| `org.guardador` | Dónde se guardan los envíos (interfaz del equipo) | `GuardadorDeRespuestas`, `GuardadorPostgres`, `GuardadorFalso` (tests) |
| `org.auth` | Login con Google y sesión JWT | `VerificadorGoogle(Real)`, `ServicioJwt` |
| `org.servidor` | HTTP: rutas, CORS, errores, límite de envíos | `EncuestaServer`, `LimitadorDeEnvios`, `ReactLauncher` (solo dev) |
| `org.serializadores` | DTOs de la API, JSON y CSV | `DatosPregunta`, `DatosEncuesta`, `Pedidos`, `ExportadorCSV`, `Json` |

Las dependencias van en un solo sentido: `servidor → servicio → modelo`. El servicio solo usa las **interfaces** `RepositorioEncuestas`, `GuardadorDeRespuestas` y `LectorDeEnvios`. Por eso la API se puede testear entera en memoria.

### Jerarquía de preguntas

```
Pregunta                         "Abierta"        texto/número/email/regex con reglas
└── PreguntaRespuestasCerradas   "Cerrada"        una opción
    ├── PreguntaSemiCerradaSemiAbierta "Semi-Cerrada"  una opción; alguna abre "¿Cuál?"
    └── PreguntaRespuestaMultiple      "Multiple"      varias opciones (mín/máx)
        └── PreguntaSemiMultiple       "Semi-Multiple" varias; alguna abre "¿Cuál?"
```

Cada pregunta sabe:
- `validar(ValorRespuesta)`: los errores de lo que se respondió.
- `normalizar(ValorRespuesta)`: la `Respuesta` lista para guardar.
- `validarDefinicion()`: los errores de la definición que armó el admin.

Las subclases solo redefinen `permiteVarias()` y `permiteTextoLibre()`.

### API

| Método | Ruta | Auth | Respuesta |
|---|---|---|---|
| GET | `/health` | – | `ok` (healthcheck y keep-alive) |
| POST | `/api/auth/google` | – | `{credential}` → `{token, email, expira}`; 401 si el token es inválido, 403 si el email no es admin |
| GET | `/api/encuestas/{slug}` | – | Definición pública. 404 si no existe o no está publicada |
| POST | `/api/encuestas/{slug}/envios` | – | `{idempotencyKey, respuestas:[{preguntaId, opciones[], texto}], website}` → 201; 400 con `errores` por pregunta; 429 si se pasa del límite |
| GET | `/api/admin/encuestas` | admin | Listado con cantidad de preguntas y de envíos |
| POST | `/api/admin/encuestas` | admin | Crea un borrador → 201 |
| GET / PUT | `/api/admin/encuestas/{id}` | admin | Ver / editar (PUT solo en borrador; si no, 409) |
| POST | `/api/admin/encuestas/{id}/publicar` | admin | Publica un borrador o reabre una cerrada |
| POST | `/api/admin/encuestas/{id}/cerrar` | admin | Cierra una publicada (si no, 409) |
| POST | `/api/admin/encuestas/{id}/duplicar` | admin | Copia en borrador → 201 |
| PUT | `/api/admin/encuestas/{id}/formato-export` | admin | `{formatoExport: CODIGO\|TEXTO\|AMBOS}`, en cualquier estado |
| GET | `/api/admin/encuestas/{id}/respuestas.csv` | admin | CSV (`Content-Disposition` con el nombre del archivo) |
| POST | `/api/admin/exportaciones` | admin | `{encuestaIds:[...]}` → ZIP con un CSV por encuesta (máx. 50) |

Todos los errores tienen la forma `{ "error": "mensaje", "errores": ... }`.

### Flujo de una respuesta

1. El front pide `GET /api/encuestas/{slug}` y muestra una pregunta por vez. Cada una se valida con `validacion.js` antes de avanzar.
2. Al final hace **un único** `POST .../envios` con todas las respuestas y un `idempotencyKey` generado al abrir la página.
3. `EncuestaServer` aplica el límite por IP y el honeypot, y llama a `ServicioEncuestas.registrarEnvio`.
4. El servicio busca la encuesta (tiene que estar publicada), la valida entera con `Encuesta.validar` y normaliza las respuestas.
5. `GuardadorPostgres` guarda el envío y sus respuestas **en una transacción**. Si la `idempotencyKey` ya existe, no hace nada.
6. El front guarda `respondida:<slug>` en `localStorage` y muestra el agradecimiento.

### Flujo del admin

1. El botón de Google entrega un *ID token* y el front lo manda a `/api/auth/google`.
2. `VerificadorGoogleReal` valida el token y `Configuracion.esAdmin` revisa el email.
3. `ServicioJwt` emite un JWT de 8 h que el front guarda en `sessionStorage`.
4. Cada pedido a `/api/admin/*` pasa por `exigirAdmin`, que verifica el JWT y vuelve a consultar `ADMIN_EMAILS`.

### Esquema de la base

Lo define [`V1__esquema_inicial.sql`](../Encuesta/src/main/resources/db/migration/V1__esquema_inicial.sql).

```
encuestas(id, slug UNIQUE, titulo, descripcion, estado, formato_export, creada_en, publicada_en, creada_por)
preguntas(id, encuesta_id → encuestas, posicion, codigo, tipo, enunciado, opciones jsonb, obligatoria, reglas jsonb)
envios(id, encuesta_id → encuestas, enviado_en, idempotency_key UNIQUE)
respuestas(envio_id → envios, pregunta_id → preguntas, opciones_elegidas int[], texto, numero)  PK(envio_id, pregunta_id)
```

Ejemplos de consultas para el dashboard futuro:

```sql
-- Cantidad por opción de una pregunta cerrada
SELECT unnest(opciones_elegidas) AS codigo, COUNT(*) FROM respuestas WHERE pregunta_id = :p GROUP BY 1;

-- Promedio de edad
SELECT AVG(numero) FROM respuestas WHERE pregunta_id = :edad;

-- Cruce entre dos preguntas (sexo × ideología)
SELECT s.opciones_elegidas[1] AS sexo, i.opciones_elegidas[1] AS ideologia, COUNT(*)
FROM respuestas s JOIN respuestas i ON i.envio_id = s.envio_id
WHERE s.pregunta_id = :sexo AND i.pregunta_id = :ideologia
GROUP BY 1, 2;
```

### Migraciones y seeder

- `db/migration/V*__*.sql`: el esquema. Flyway las aplica al arrancar, en todos los entornos. **Nunca se edita una migración ya aplicada:** se agrega una nueva (`V2__...`).
- `db/seed/R__seed_prueba_piloto.sql`: la encuesta "Prueba piloto". Se aplica solo en dev y preview ([ADR 013](decisiones.md#013)).

## Frontend (`Frontend/`)

React 19 + Vite + React Router (modo declarativo). Rutas definidas en `src/main.jsx`:

| Ruta | Componente | Qué hace |
|---|---|---|
| `/e/:slug` | `ResponderEncuesta.jsx` | Responder una encuesta (público) |
| `/admin/login` | `admin/Login.jsx` | Botón de Google |
| `/admin` | `admin/Listado.jsx` | Listado, acciones y descarga CSV / ZIP |
| `/admin/encuestas/nueva` y `/:id` | `admin/Editor.jsx` + `admin/EditorPregunta.jsx` | Crear / editar / ver |

Módulos compartidos:
- `api.js`: cliente HTTP. Agrega el Bearer en las rutas de admin y, ante un 401, vuelve al login.
- `sesion.js`: guarda la sesión en `sessionStorage`.
- `validacion.js`: espejo de la validación del backend ([ADR 009](decisiones.md#009)).
- `admin/presets.js`: presets de reglas (Edad, DNI, Email, Teléfono).

Componentes de pregunta:
- `pregunta_abierta.jsx`.
- `opciones_lista.jsx`: la lista de opciones que comparten los cuatro tipos con opciones (radio o checkbox, más el "¿Cuál?").
- `pregunta_cerrada.jsx`, `pregunta_semi_cerrada.jsx`, `pregunta_multiple.jsx` y `pregunta_semi_multiple.jsx`: delegan en `opciones_lista.jsx`.

`public/_redirects` hace que Netlify sirva `index.html` en cualquier ruta, como necesita una SPA.

## Tests

| Archivo | Qué cubre | Necesita |
|---|---|---|
| `TestsPregunta` | Validación y normalización de cada tipo y regla | – |
| `TestEncuesta` | Validación de envíos completos, definición, duplicar | – |
| `TestExportadorCSV` | Columnas, formatos CODIGO/TEXTO/AMBOS, `_otro`, escape, BOM, zona horaria | – |
| `TestConfiguracion` | Valores por defecto por entorno, seeder prohibido en prod, `ADMIN_EMAILS`, URL de Neon | – |
| `TestEncuestaServer` | La API completa (auth, estados, CSV, ZIP, idempotencia, concurrencia, límite, honeypot) | – (en memoria) |
| `TestPostgres` | Repositorios, seeder e idempotencia contra un Postgres real | Docker (Testcontainers) |

Cómo correrlos: [desarrollo-local.md](desarrollo-local.md#tests).
