# Registro de decisiones de diseño (ADRs)

Cada entrada explica **qué** se decidió, **por qué** y **qué alternativas se descartaron**.
Si una decisión cambia, no se borra: se agrega una nueva entrada que la reemplaza y se marca la vieja como *Reemplazada*.

| # | Decisión | Estado |
|---|----------|--------|
| 001 | [Postgres (Neon) como fuente de verdad; sin Google Sheets](#001) | Aceptada |
| 002 | [Hosting: Netlify + Render + Neon, todo en plan gratuito](#002) | Aceptada |
| 003 | [Login del admin con Google + JWT propio en header Bearer](#003) | Aceptada |
| 004 | [Modelo de datos: encuestas, preguntas, envíos y respuestas](#004) | Aceptada |
| 005 | [Opciones con código numérico y "abre texto" por opción](#005) | Aceptada |
| 006 | [Formato del CSV elegible por encuesta (código / texto / ambos)](#006) | Aceptada |
| 007 | [Ciclo de vida: borrador → publicada → cerrada; esquema congelado al publicar](#007) | Aceptada |
| 008 | [Preguntas como validadores inmutables (fin del `Stack` compartido)](#008) | Aceptada |
| 009 | [Validación en front y back, con el back como autoridad](#009) | Aceptada |
| 010 | [Anonimato y anti-abuso sin guardar datos personales](#010) | Aceptada |
| 011 | [Acceso a datos con JDBI + Flyway + HikariCP (sin ORM)](#011) | Aceptada |
| 012 | [Tres entornos: local (Docker), preview y prod (branches de Neon)](#012) | Aceptada |
| 013 | [Seeder "Prueba piloto" solo en dev y preview](#013) | Aceptada |
| 014 | [Export en bulk como ZIP de CSVs](#014) | Aceptada |
| 015 | [Los ids de las preguntas los decide el servidor](#015) | Aceptada |
| 016 | [Tests con Postgres real (Testcontainers) y Docker 29](#016) | Aceptada |
| 017 | [Postgres local en el puerto 5433](#017) | Aceptada |
| 018 | [`ReactLauncher` solo en dev](#018) | Aceptada |
| 019 | [CSV protegido contra inyección de fórmulas](#019) | Aceptada |
| 020 | [IP del límite de envíos: solo entradas de `X-Forwarded-For` agregadas por el proxy](#020) | Aceptada |

---

## 001
### Postgres (Neon) como fuente de verdad; sin Google Sheets
**Contexto.** El pedido original era que las respuestas terminen en un Google Sheet o en un CSV en la nube. Hasta ahora el backend escribía un CSV en una ruta local del servidor (`/home/maxinux/...`). En Render esa ruta no existe y además el disco se borra en cada deploy, así que **se perdían respuestas**. Hubo un intento (`GoogleSheetsGuardador`) de mandar el CSV por POST a un Apps Script.

**Decisión.** Las encuestas y las respuestas se guardan en **Postgres**, y el CSV se genera al momento de descargarlo. Se eliminó `GoogleSheetsGuardador`, por decisión del equipo.

**Por qué.**
- Una base relacional garantiza que no se pierda nada: transacciones, restricciones y backups.
- El dashboard futuro va a necesitar consultas (conteos, cruces, promedios), y eso es natural en SQL y muy incómodo en un Sheet.
- El CSV se puede regenerar siempre desde la base y en el formato que se quiera ([006](#006)).
- Google Sheets suma credenciales, cuotas de API y otro punto de falla.

**Alternativas descartadas.**
- *Solo Google Sheets:* no tiene transacciones ni sirve para consultas, y es frágil.
- *DB + sync a Sheets:* más trabajo y más credenciales para algo que el CSV ya resuelve. Se puede sumar más adelante como otra implementación de `GuardadorDeRespuestas`.
- *NoSQL (Mongo/Firestore):* los datos son muy relacionales (encuesta → preguntas → envíos → respuestas) y el dashboard va a pedir agregaciones. Postgres con `jsonb` ya da la flexibilidad necesaria donde hace falta.

## 002
### Hosting: Netlify + Render + Neon, todo en plan gratuito
**Decisión.** El frontend sigue en Netlify y el backend en Render (Docker), los dos en plan free. La base va en **Neon** (Postgres serverless, free).

**Por qué.**
- **Neon y no el Postgres de Render:** el Postgres gratuito de Render vence a los 30 días; el de Neon no vence.
- Neon tiene *branches* de base, que usamos para preview ([012](#012)).
- Costo total: USD 0/mes.

**Consecuencias.**
- Render free apaga el servicio tras unos 15 minutos sin tráfico y el primer pedido tarda 30–60 s.
  - Mitigación: un ping externo gratuito (cron-job.org / UptimeRobot) a `/health` cada 10 minutos, **solo en prod**.
  - Las 750 h/mes del plan alcanzan para un servicio 24/7.
- Neon hace *scale-to-zero*: la primera consulta después de un rato tarda menos de 1 s.

**Alternativa: self-hosted en la PC disponible.** `docker compose --profile full` + Cloudflare Tunnel (HTTPS gratis sin abrir puertos).
- A favor: sin cold starts y sin límites.
- En contra: depende de la luz y de la conexión, y los backups y el mantenimiento corren por nuestra cuenta.

Queda como plan B. El `docker-compose.yml` ya deja casi lista la migración.

## 003
### Login del admin con Google + JWT propio en header Bearer
**Decisión.**
1. El front muestra el botón de Google (Google Identity Services) y obtiene un *ID token*.
2. El backend lo verifica con la librería oficial: firma, vencimiento y que la audiencia sea `GOOGLE_CLIENT_ID`.
3. Comprueba que el email esté en `ADMIN_EMAILS`, una lista separada por comas que no distingue mayúsculas.
4. Si todo da bien, emite un **JWT propio** (HS256, 8 h) que el front manda como `Authorization: Bearer`.

**Por qué.**
- Pedido explícito: OAuth de Google por seguridad. Hoy es una sola cuenta, pero la lista permite sumar más sin tocar código.
- Con el JWT propio no se consulta a Google en cada pedido.
- **Bearer y no cookie:** Netlify y Render son dominios distintos, y las cookies de terceros son cada vez menos confiables en los navegadores.
- `ADMIN_EMAILS` se vuelve a consultar en **cada** pedido. Si se saca un email de la lista, pierde el acceso con el próximo deploy, aunque tenga un JWT vigente.

**Alternativas descartadas.**
- *Link secreto de admin:* más simple, pero el equipo pidió Google.
- *Usuario y contraseña propios:* habría que guardar contraseñas y armar recuperación de cuenta.

## 004
### Modelo de datos: encuestas, preguntas, envíos y respuestas
```
encuestas 1──n preguntas
encuestas 1──n envios 1──n respuestas n──1 preguntas
```
- Una **respuesta** corresponde a **una pregunta**.
- Un **envío** es el formulario completo que manda una persona: agrupa una respuesta por cada pregunta que contestó.

**Por qué existe `envios` aunque todo sea anónimo.**
- Sin él no se sabe qué respuestas son de la misma persona, y entonces no se pueden armar las filas del CSV (una fila = una persona) ni cruzar preguntas en el dashboard (p.ej. edad × ideología).
- Guarda una sola vez la fecha y la `idempotency_key`.
- Permite contar participantes con un `COUNT(*)`.

**Columnas tipadas en `respuestas`:**
- `opciones_elegidas int[]`: los códigos elegidos.
- `texto`: la respuesta abierta o el "¿Cuál?".
- `numero numeric`: el valor de las abiertas con formato entero o decimal.

Así el dashboard puede hacer `GROUP BY` y promedios en SQL sin parsear texto.

**Opciones y reglas en `jsonb`** dentro de `preguntas`: son estructuras chicas que siempre se leen junto con la pregunta, y así se evitan dos tablas extra.

Archivo: `Encuesta/src/main/resources/db/migration/V1__esquema_inicial.sql`.

## 005
### Opciones con código numérico y "abre texto" por opción
**Contexto.** El modelo de encuesta del negocio (`docs/modelos/prueba_piloto.csv`) numera las opciones (1 = Masculino, 2 = Femenino…). Además, el "Otro: ¿Cuál?" **no siempre va último**: en P5, "Otro" es el 5 y "Ninguna" el 6.

**Decisión.**
- Cada opción es `{codigo, texto, abreTexto}`.
- Los códigos se pueden editar y por defecto van de 1 a n.
- **Cualquier** opción puede abrir texto, pero solo en los tipos *Semi-cerrada* y *Semi-múltiple*.
- Cada pregunta tiene además un **código** (`P1`, `P2`…) que se usa como encabezado del CSV.

**Alternativa descartada:** un "Otro" implícito al final. No respeta el orden ni los códigos del negocio.

## 006
### Formato del CSV elegible por encuesta (código / texto / ambos)
**Decisión.** Al crear la encuesta, el creador elige qué guarda el CSV para las preguntas de opciones:

| Formato | Columnas | Ejemplo |
|---|---|---|
| `CODIGO` | `P1` | `1` |
| `TEXTO` | `P1` | `Masculino` |
| `AMBOS` | `P1_cod` y `P1_texto` | `1` y `Masculino` |

Otras reglas del CSV:
- Si alguna opción abre texto, se suma una columna `P5_otro` con lo que se escribió en "¿Cuál?". Así lo pide la planilla del negocio: "esto se carga como otra columna".
- Las selecciones múltiples se unen con `|` (p.ej. `2|5`).
- El archivo lleva BOM UTF-8 para que Excel muestre bien los acentos.
- El escape de comas y comillas lo hace Apache Commons CSV.
- `enviado_en` va en hora argentina (ISO-8601 con offset).

**Por qué en la encuesta y no en la descarga.** Pedido del usuario. En la base siempre se guarda el **código**, así que el formato se puede cambiar en cualquier momento (incluso con la encuesta publicada) sin perder información.

## 007
### Ciclo de vida: borrador → publicada → cerrada; esquema congelado al publicar
- `BORRADOR`: se edita libremente y no acepta respuestas.
- `PUBLICADA`: acepta respuestas y **sus preguntas ya no se pueden cambiar**.
- `CERRADA`: no acepta respuestas y se puede reabrir (vuelve a `PUBLICADA`).
- Para "editar" una encuesta publicada se usa **Duplicar**, que crea una copia en borrador con ids nuevos.

**Por qué.** Si se cambian las preguntas con respuestas ya cargadas, el CSV queda inconsistente: columnas que no corresponden, códigos que cambiaron de significado.

**Visibilidad pública.** Una encuesta en borrador, cerrada o inexistente responde el mismo 404 ("Encuesta no disponible"), para no revelar nada.

## 008
### Preguntas como validadores inmutables (fin del `Stack` compartido)
**Contexto.** Antes, cada `Pregunta` guardaba su respuesta y su estado (patrón State). El servidor tenía un `Stack<Encuesta>` global: cada `GET /preguntas` apilaba una copia y cada `POST` sacaba la de arriba. Con dos personas respondiendo a la vez, cada una podía tomar la copia de la otra.

**Decisión.** Se mantiene la **jerarquía polimórfica** del equipo:

```
Pregunta (Abierta)
└── PreguntaRespuestasCerradas (Cerrada)
    ├── PreguntaSemiCerradaSemiAbierta (Semi-Cerrada)
    └── PreguntaRespuestaMultiple (Multiple)
        └── PreguntaSemiMultiple (Semi-Multiple)
```

Pero ahora las preguntas son **definiciones inmutables** con estas operaciones:
- `validar(ValorRespuesta)`: devuelve la lista de errores.
- `normalizar(ValorRespuesta)`: devuelve la `Respuesta` lista para guardar.
- `validarDefinicion()`: revisa errores de la definición que armó el admin.

Cada envío llega completo en un solo POST y se procesa sin estado compartido.

**Se eliminaron:** `EstadoPregunta*`, `RespuestaVacia`, `RespuestaMultiple`, `ClassEncuesta`, `ClassPregunta`, `CreadorDeCSV`, `RecibidorRespuesta`.

## 009
### Validación en front y back, con el back como autoridad
**Decisión.** Las reglas se definen por pregunta (`reglas` en jsonb) y se aplican en los dos lados:
- **Front** (`Frontend/src/validacion.js`): da feedback inmediato.
- **Back** (`org.modelo` + `ValidadorFormato`): es la fuente de verdad. Ante un error responde 400 con el detalle **por pregunta**.

Reglas soportadas:
- **Abiertas:** `formato` (`texto`, `entero`, `decimal`, `email` o `regex`), `min`/`max`, `minLargo`/`maxLargo`, `patron` y `mensajeError`.
- **Opciones:** `minSelecciones`/`maxSelecciones` y `maxLargoOtro`.

Detalles:
- El formato **entero rechaza puntos** ("30.123.456" no es un DNI válido). El mensaje lo aclara, y `mensajeError` permite redactarlo a medida.
- Si se repite la lógica en los dos lados, la del backend manda. Los tests de `TestsPregunta` documentan el comportamiento esperado.

## 010
### Anonimato y anti-abuso sin guardar datos personales
- No se guarda IP, user-agent ni cookies de identificación. Del envío solo queda la fecha.
- **Límite de envíos:** 10 por minuto por IP, en memoria (`LimitadorDeEnvios`). La IP nunca toca la base y el límite se reinicia con cada deploy.
- **Honeypot:** un campo oculto `website`. Si llega completo es un bot: se responde 201 pero no se guarda nada.
- **Idempotencia:** el navegador genera un `idempotencyKey` (UUID) por formulario y en la base es `UNIQUE`. Un doble click o un reintento no duplican el envío.
- **"Ya respondiste":** el navegador guarda una marca en `localStorage`. Se puede saltear borrando los datos del navegador, y para la v1 se acepta. Evitarlo del todo requeriría identificar a las personas, lo que contradice el anonimato.
- **Tamaño máximo del cuerpo del pedido:** 256 KB.

## 011
### Acceso a datos con JDBI + Flyway + HikariCP (sin ORM)
- **JDBI:** SQL explícito y liviano. El modelo es chico y queremos ver exactamente qué consultas se hacen, sobre todo para el dashboard futuro.
- **Flyway:** migraciones versionadas (`db/migration/V*`) que se aplican solas al arrancar, en todos los entornos.
- **HikariCP:** pool de hasta 5 conexiones, porque Neon free admite pocas y el tráfico es bajo.

**Alternativa descartada:** Hibernate/JPA. Agrega mucha complejidad y magia para cuatro tablas.

## 012
### Tres entornos: local (Docker), preview y prod (branches de Neon)
| | Local | Preview | Prod |
|---|---|---|---|
| Base | Postgres 16 en Docker | Neon, branch `preview` | Neon, branch `main` |
| Backend | `./gradlew run` o `docker compose --profile full` | 2º servicio en Render (rama `develop`) | Render (rama `master`) |
| Front | `npm run dev` (puerto 5175) | Netlify, *branch deploy* de `develop` | Netlify (`master`) |
| Seeder | Sí | Sí | **Nunca** |

- `ENV` (`dev`/`preview`/`prod`) define los valores por defecto y las validaciones de `Configuracion`.
- En dev **todo tiene valores por defecto**: alcanza con `docker compose up -d db` + `./gradlew run`.
- `DATABASE_URL` acepta el formato de Neon (`postgresql://...`) y lo convierte a JDBC. El parámetro `channel_binding`, que agrega Neon y pgjdbc no entiende, se descarta.

## 013
### Seeder "Prueba piloto" solo en dev y preview
**Decisión.** La encuesta modelo del negocio (`docs/modelos/prueba_piloto.csv`) se carga con una migración **repeatable** de Flyway: `db/seed/R__seed_prueba_piloto.sql`.
- Tiene ids fijos y hace upserts. Es idempotente y se vuelve a aplicar sola si se edita el archivo.
- La carpeta `db/seed` solo se incluye si `ENV` es `dev` o `preview`. Con `ENV=prod` y `SEED=true`, la app **no arranca**, a propósito.

Datos de la encuesta:
- Slug: `piloto`. Link local: `http://localhost:5175/e/piloto`.
- Regla de edad: entero entre 0 y 150.
- Se corrigieron dos tipeos del original: "¿Cúal" → "¿Cuál" e "idiología" → "ideología".

**Pendiente con el negocio:** la planilla dice "24 provincias" pero no da los códigos. Se usaron las 23 provincias + CABA en orden alfabético (1 Buenos Aires … 24 Tucumán). Hay que confirmar si usan otra codificación, por ejemplo la de INDEC.

## 014
### Export en bulk como ZIP de CSVs
**Decisión.** En el listado del admin se marcan varias encuestas y se descarga un ZIP con un CSV por encuesta (`POST /api/admin/exportaciones`, hasta 50 a la vez).

**Por qué no un solo CSV.** Cada encuesta tiene columnas distintas, así que unirlas daría un archivo sin sentido.

Detalles:
- El ZIP se genera en streaming con `java.util.zip`, sin dependencias nuevas.
- Primero se validan todos los ids y recién después se empieza a escribir. Así un id inválido devuelve 400 o 404 limpio y no un ZIP roto.

## 015
### Los ids de las preguntas los decide el servidor
**Contexto.** Los tests contra Postgres encontraron un bug: `preguntas.id` es clave primaria **global** y se insertaba con `ON CONFLICT DO NOTHING`. Si el editor mandaba un id que ya usaba una pregunta de **otra** encuesta, la pregunta **se perdía en silencio**.

**Decisión.**
- Al crear una encuesta, el servidor siempre genera ids nuevos. Al editarla, solo conserva un id si ya pertenece a esa misma encuesta.
- En borradores, el INSERT no lleva `ON CONFLICT`: si algo choca, falla y la transacción se deshace entera.
- Cubierto por `TestPostgres.unIdDePreguntaRepetido...` y `TestEncuestaServer.editarConIdsDePreguntaAjenos...`.

## 016
### Tests con Postgres real (Testcontainers) y Docker 29
- Los repositorios se prueban contra un **Postgres real** levantado con Testcontainers (`TestPostgres`). Si no hay Docker, esos tests se saltean.
- La API y el servicio se prueban sin base, con `RepositorioEncuestasEnMemoria` y `GuardadorFalso`.
- **Docker Engine 29** exige la API ≥ 1.44, y Testcontainers 1.x negocia una más vieja. En ese caso los tests **se saltean sin avisar**. La solución está en `src/test/resources/docker-java.properties` (`api.version=1.44`).

## 017
### Postgres local en el puerto 5433
**Decisión.** El Postgres del `docker-compose.yml` escucha en el **5433** por defecto (se cambia con `DB_PORT`), y la URL de dev apunta a `localhost:5433`.

**Por qué.** Es común tener un Postgres instalado en la máquina ocupando el 5432 (pasa en la PC de desarrollo), y así se evita el choque.

## 018
### `ReactLauncher` solo en dev
**Contexto.** El commit `e0b83bf` hizo que `./gradlew run` levante el front (`npm run dev`) cuando no es producción.

**Decisión.** Se mantiene, con tres ajustes:
- Corre **solo con `ENV=dev`**. Con la condición anterior (`!produccion`), el backend de preview en Render habría intentado correr npm.
- Se puede apagar con `LAUNCH_FRONTEND=false`.
- Funciona en Windows: usa `npm.cmd` y `File.pathSeparator`.

El puerto de Vite queda fijo en **5175** (`strictPort`) para que coincida con CORS y con el OAuth client de Google.

## 019
### CSV protegido contra inyección de fórmulas
**Contexto.** Las respuestas abiertas y los "¿Cuál?" los escribe cualquier persona, de forma anónima. Si alguien responde `=HYPERLINK("http://…")` o `@SUM(…)`, Excel, LibreOffice o Google Sheets lo ejecutan como fórmula cuando el admin abre el CSV. Esto se conoce como *CSV injection*. Puede servir para mandar datos de la planilla afuera o para engañar al admin con un link.

**Decisión.** `ExportadorCSV.celdaSegura` le antepone un apóstrofo (`'`) a todo texto que empiece con `=`, `+`, `-`, `@`, tabulación o retorno de carro. Así la planilla lo muestra como texto. Se aplica a las respuestas abiertas, a las columnas `_otro` y a los textos de las opciones.

**Excepción.** Un número con signo (`-5`, `+3,5`) se deja tal cual, para que siga siendo un número en la planilla.

**Alternativas descartadas.**
- Rechazar esos caracteres al responder: también bloquearía respuestas legítimas, como un teléfono `+54…` o un texto que empieza con guion.
- Escaparlos al guardar en la base: ensuciaría los datos para el dashboard. El riesgo existe solo en la planilla, así que se resuelve en el export.

## 020
### IP del límite de envíos: solo entradas de `X-Forwarded-For` agregadas por el proxy
**Contexto.** El límite de 10 envíos por minuto por IP ([010](#010)) tomaba la **primera** entrada de `X-Forwarded-For`. Esa entrada la escribe el cliente: con mandar un valor distinto en cada pedido se salteaba el límite.

**Decisión.** Cada proxy agrega al **final** del header la IP desde la que recibió el pedido. Por eso se toma la entrada N-ésima desde la derecha, donde N = `TRUSTED_PROXY_HOPS`, la cantidad de proxies propios delante del backend:
- default `1` en preview y prod (el balanceador de Render);
- default `0` en dev (sin proxy: se usa la IP de la conexión).

Lo implementa `EncuestaServer.ipDelCliente`.

**Cómo ajustarlo.** Si en Render a todas las personas les aparece "demasiados envíos" a la vez, es que hay más de un proxy y la entrada que se toma es la IP de un proxy, compartida por todos. Hay que subir `TRUSTED_PROXY_HOPS`.

**Alternativas descartadas.** Usar un header propio de la plataforma (`CF-Connecting-IP`, `True-Client-IP`) ata el código a un proveedor en particular y no está garantizado en Render.
