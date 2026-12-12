# Encuestas

Aplicación para crear **encuestas anónimas**, compartirlas con un link y descargar las respuestas en **CSV**.

- **Quien responde** abre `/e/<link>`, sin registrarse. No se guarda nada que la identifique.
- **El admin** entra con su cuenta de Google en `/admin`. Desde ahí crea encuestas con 5 tipos de pregunta y reglas de validación (edad, DNI, email…), las publica, copia el link y descarga las respuestas en CSV, de a una encuesta o varias juntas en un ZIP.

| Parte | Stack | Hosting |
|---|---|---|
| `Frontend/` | React 19 + Vite + React Router | Netlify |
| `Encuesta/` | Java 17 + Javalin 6 + JDBI + Flyway | Render (Docker) |
| Base de datos | Postgres | Neon (local: Docker) |

## Empezar

```bash
docker compose up -d db                 # Postgres local (puerto 5433)
cd Encuesta && ./gradlew run            # backend :8080 + front :5175 (en dev lo levanta solo)
```

Encuesta de ejemplo: http://localhost:5175/e/piloto · Panel: http://localhost:5175/admin

Sin JDK, o para más opciones: [docs/desarrollo-local.md](docs/desarrollo-local.md).

## Documentación

| Documento | Contenido |
|---|---|
| [docs/arquitectura.md](docs/arquitectura.md) | Componentes, API, esquema de la base, flujos, tests |
| [docs/decisiones.md](docs/decisiones.md) | Decisiones de diseño (ADRs): qué se decidió y por qué |
| [docs/desarrollo-local.md](docs/desarrollo-local.md) | Cómo correr, configurar y testear en local |
| [docs/deploy.md](docs/deploy.md) | Neon, Google OAuth, Render, Netlify; preview y producción |
| [docs/modelos/prueba_piloto.csv](docs/modelos/prueba_piloto.csv) | Modelo de encuesta del negocio (fuente del seeder) |
