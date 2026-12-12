# Desarrollo local

## Requisitos

- **Docker Desktop**, para Postgres y para compilar o testear si no hay JDK.
- **Node.js 20+** y npm, para el frontend.
- **JDK 17**: opcional. Sin JDK, el backend se puede correr y testear dentro de Docker (ver abajo).

## Levantar todo

### Opción A: backend con Gradle (requiere JDK 17)

```bash
docker compose up -d db          # Postgres 16 en localhost:5433
cd Encuesta
./gradlew run                    # backend en :8080; en dev también levanta el front (npm run dev) en :5175
```

`./gradlew run` funciona **sin configurar nada**:

| Qué hace | Detalle |
|---|---|
| Se conecta a la base local | `localhost:5433`, usuario y clave `encuestas` |
| Aplica las migraciones y el seeder | Queda la encuesta de prueba en http://localhost:5175/e/piloto |
| Levanta el front con `ReactLauncher` | Se apaga con `LAUNCH_FRONTEND=false`. En Linux/macOS con nvm, si no encuentra npm, definir `NODE_BIN` |

### Opción B: todo en contenedores (sin JDK)

```bash
docker compose --profile full up -d --build   # Postgres + backend en :8080
cd Frontend && npm install && npm run dev      # front en :5175
```

Esta opción también sirve para **hostear en una PC** de la red local. Para exponerla a internet, ver [deploy.md](deploy.md#alternativa-pc-propia).

### URLs

| URL | Qué es |
|---|---|
| http://localhost:5175/e/piloto | Encuesta de ejemplo (seeder) |
| http://localhost:5175/admin | Panel de administración |
| http://localhost:8080/health | Healthcheck del backend |

## Login del admin en local

Hace falta un OAuth client de Google ([deploy.md](deploy.md#2-google-oauth) explica cómo crearlo) que tenga `http://localhost:5175` como origen autorizado. Después hay que completar el mismo Client ID en tres archivos, todos ignorados por git:

| Archivo | Lo usa | Variables |
|---|---|---|
| `Encuesta/.env` (copiar desde `.env.example`) | `./gradlew run` | `GOOGLE_CLIENT_ID`, `ADMIN_EMAILS` |
| `.env` en la raíz del repo | `docker compose --profile full up` | `GOOGLE_CLIENT_ID`, `ADMIN_EMAILS` |
| `Frontend/.env.development.local` | `npm run dev` (pisa a `.env.development`) | `VITE_GOOGLE_CLIENT_ID` |

Reiniciar el backend y el front después de cambiarlos.

## Variables de entorno

| Variable | Dónde | Default en dev | Descripción |
|---|---|---|---|
| `ENV` | backend | `dev` | `dev`, `preview` o `prod`. Define los defaults y las validaciones |
| `PORT` | backend | `8080` | Puerto HTTP |
| `DATABASE_URL` | backend | `jdbc:postgresql://localhost:5433/encuestas` | Acepta el formato de Neon (`postgresql://user:pass@host/db?sslmode=require`) o JDBC |
| `DB_USER` / `DB_PASSWORD` | backend | `encuestas` (solo con la URL local) | Si la URL no los trae |
| `GOOGLE_CLIENT_ID` | backend | – | OAuth client de Google |
| `ADMIN_EMAILS` | backend | – | Emails admin, separados por coma |
| `JWT_SECRET` | backend | secreto de dev | **Obligatorio** fuera de dev, mínimo 32 caracteres |
| `FRONTEND_URL` | backend | `http://localhost:5175` | Orígenes permitidos por CORS, separados por coma |
| `SEED` | backend | `true` (dev/preview) | Seeder del piloto. Con `ENV=prod` y `SEED=true` la app no arranca |
| `TRUSTED_PROXY_HOPS` | backend | `0` (`1` fuera de dev) | Proxies propios delante del backend; define qué entrada de `X-Forwarded-For` es la IP real ([ADR 020](decisiones.md#020)) |
| `LAUNCH_FRONTEND` | backend | `true` | Solo en dev: levantar `npm run dev` |
| `VITE_API_URL` | front | `http://localhost:8080` | URL del backend |
| `VITE_GOOGLE_CLIENT_ID` | front | – | El mismo client id |

## Puertos

| Servicio | Puerto | Por qué |
|---|---|---|
| Front (Vite) | **5175** | Fijo (`strictPort`): coincide con CORS y con el OAuth client |
| Backend | 8080 | |
| Postgres local | **5433** | Evita chocar con un Postgres instalado en la máquina en el 5432. Se cambia con `DB_PORT` |

## Base de datos local

```bash
docker compose exec db psql -U encuestas            # consola SQL
docker compose down                                 # apagar (los datos quedan en el volumen)
docker compose down -v                              # apagar y BORRAR los datos
```

El seeder se vuelve a aplicar solo si se edita `R__seed_prueba_piloto.sql`. Para empezar de cero: `docker compose down -v`.

## Tests

### Backend

Con JDK:

```bash
cd Encuesta && ./gradlew test
```

Sin JDK, dentro de Docker. Se le pasa el socket de Docker para que Testcontainers pueda levantar Postgres:

```bash
docker run --rm -v "$PWD/Encuesta:/app" -v gradle-cache-encuestas:/home/gradle/.gradle \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -e TESTCONTAINERS_RYUK_DISABLED=true \
  -w /app gradle:8-jdk17 gradle test --no-daemon
```

En Git Bash para Windows, anteponer `MSYS_NO_PATHCONV=1` y usar una ruta tipo `C:/...` en el primer `-v`.

Si no hay Docker, los tests de `TestPostgres` **se saltean**. Para ver cuántos corrieron, mirar `build/test-results/test/TEST-TestPostgres.xml`.

> Docker Engine 29 exige la API ≥ 1.44. El archivo `src/test/resources/docker-java.properties` la fija; sin él, Testcontainers 1.x no detecta Docker ([ADR 016](decisiones.md#016)).

### Frontend

```bash
cd Frontend && npm run lint && npm run build
```

## Cambios frecuentes

| Cambio | Qué hacer |
|---|---|
| **Cambiar el esquema** | Agregar `Encuesta/src/main/resources/db/migration/V2__descripcion.sql`. Nunca editar una migración ya aplicada |
| **Cambiar la encuesta de ejemplo** | Editar `db/seed/R__seed_prueba_piloto.sql` (se reaplica sola) y su fuente `docs/modelos/prueba_piloto.csv` |
| **Agregar una regla de validación** | Implementarla en `ValidadorFormato.java` **y** en `Frontend/src/validacion.js`, con tests en `TestsPregunta` |
| **Agregar un tipo de pregunta** | Subclase en `org.modelo` + `FabricaDePreguntas` + el `CHECK` de `preguntas.tipo` (migración nueva) + componente en el front + `TIPOS` en `validacion.js` |
