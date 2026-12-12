# Deploy: preview y producción

| | Preview | Producción |
|---|---|---|
| Rama de git | `develop` | `master` |
| Front | Netlify, *branch deploy* de `develop` | Netlify, rama `master` |
| Backend | Render, servicio `encuestas-api-preview` | Render, servicio actual |
| Base | Neon, branch `preview` | Neon, branch `main` |
| Seeder "Prueba piloto" | Sí | **No** |
| Keep-alive | No (que duerma) | Sí |

Flujo de trabajo: rama de feature → PR a `develop` → se deploya a preview → probar → PR de `develop` a `master` → producción. Flyway aplica las migraciones al arrancar en cada entorno.

Costo: **USD 0/mes** con los planes gratuitos ([ADR 002](decisiones.md#002)).

## 1. Neon (base de datos)

1. Crear una cuenta en https://neon.tech y un proyecto (región más cercana, p.ej. `sa-east-1` São Paulo).
2. La branch `main` es la de **producción**. En *Connection details* copiar el connection string (`postgresql://...?sslmode=require`).
3. Crear la branch `preview` desde `main` y copiar su connection string.
   - Al crearse, copia los datos de `main`.
   - Se puede resetear desde el panel cuando haga falta.

No hace falta crear tablas: el backend las crea al arrancar.

## 2. Google OAuth

1. https://console.cloud.google.com → crear o elegir un proyecto.
2. *APIs y servicios → Pantalla de consentimiento de OAuth*. Solo inician sesión los encuestadores; quienes responden nunca se loguean.
   - Si los encuestadores tienen cuentas de **Google Workspace** con un dominio propio (`@empresa.com`) y el proyecto pertenece a esa organización: tipo **Interno**. Solo pueden entrar cuentas de ese dominio.
   - Si usan cuentas **@gmail.com**: tipo **Externo**, porque Interno no está disponible sin Workspace. Dejar la app en modo **Prueba**, sin publicar, y cargar a cada encuestador como *usuario de prueba*. Así Google bloquea cualquier otra cuenta antes de llegar al backend. Se puede tener hasta 100 usuarios de prueba.
   - En los dos casos, el backend además solo acepta los emails de `ADMIN_EMAILS`. Al sumar un encuestador hay que agregarlo en los dos lugares.
3. *Credenciales → Crear credenciales → ID de cliente de OAuth → Aplicación web*.
4. En **Orígenes de JavaScript autorizados** agregar:
   - `http://localhost:5175` (desarrollo)
   - la URL de preview de Netlify (p.ej. `https://develop--<sitio>.netlify.app`)
   - la URL de producción de Netlify (y el dominio propio, si hay uno)
5. Copiar el **ID de cliente**. Va en `GOOGLE_CLIENT_ID` (backend) y en `VITE_GOOGLE_CLIENT_ID` (front). No es secreto.

## 3. Render (backend)

### Producción (servicio existente)

En *Environment* del servicio:

| Variable | Valor |
|---|---|
| `ENV` | `prod` (el `Dockerfile` ya lo pone, pero conviene explicitarlo) |
| `DATABASE_URL` | connection string de Neon, branch `main` |
| `GOOGLE_CLIENT_ID` | el ID de cliente |
| `ADMIN_EMAILS` | `cuenta@gmail.com` (separar con coma si son varias) |
| `JWT_SECRET` | generar con `openssl rand -base64 48`. **Secreto**: no reutilizarlo en preview |
| `FRONTEND_URL` | URL de Netlify de producción (y el dominio propio, separado por coma) |

Para el healthcheck: *Settings → Health Check Path* = `/health`.

### Preview (servicio nuevo)

*New → Web Service*, mismo repo, **rama `develop`**, *Root directory* `Encuesta`, runtime Docker, plan Free. Variables:

| Variable | Valor |
|---|---|
| `ENV` | `preview` (**obligatorio**: el `Dockerfile` pone `prod` por defecto) |
| `DATABASE_URL` | connection string de Neon, branch `preview` |
| `GOOGLE_CLIENT_ID`, `ADMIN_EMAILS` | igual que en prod |
| `JWT_SECRET` | **otro** secreto distinto al de prod |
| `FRONTEND_URL` | URL de preview de Netlify |

Con `ENV=preview` el seeder carga la encuesta piloto, que queda en `/e/piloto`.

### Keep-alive (solo producción)

Render free apaga el servicio tras unos 15 minutos sin tráfico, y el primer pedido después tarda 30–60 s. Para evitarlo, crear un monitor gratuito en https://cron-job.org o https://uptimerobot.com que haga `GET https://<backend-prod>.onrender.com/health` cada 10 minutos.

El servicio de preview no lleva monitor: así las 750 h/mes gratis alcanzan para los dos.

## 4. Netlify (frontend)

*Site configuration → Build & deploy*:
- **Base directory:** `Frontend`
- **Build command:** `npm run build`
- **Publish directory:** `Frontend/dist`
- **Branch deploys:** activar para `develop`

*Environment variables*, con valores distintos por contexto (*Different value for each deploy context*):

| Variable | Production | Branch deploys (`develop`) / Deploy previews |
|---|---|---|
| `VITE_API_URL` | `https://<backend-prod>.onrender.com` | `https://<backend-preview>.onrender.com` |
| `VITE_GOOGLE_CLIENT_ID` | el ID de cliente | el mismo |

`Frontend/public/_redirects` ya hace que rutas como `/e/abc` o `/admin` funcionen al recargar la página.

## 5. Verificación después de cada deploy

1. `GET <backend>/health` responde `ok`.
2. En preview: `/e/piloto` carga las 6 preguntas.
3. Login en `/admin` con la cuenta admin. Una cuenta no autorizada tiene que ver "no tiene permiso".
4. Crear una encuesta, publicarla, responderla en una ventana de incógnito y descargar el CSV.
5. En prod: confirmar que **no** existe `/e/piloto` y que el keep-alive está activo.

## Backups

- Neon free guarda historial para restaurar a un momento anterior (*point-in-time restore*) durante un período corto. Revisar el plan vigente.
- Para tener copia propia:

  ```bash
  pg_dump "<DATABASE_URL de main>" --format=custom -f encuestas_$(date +%F).dump
  ```

- Las respuestas también se pueden bajar en CSV/ZIP desde el panel en cualquier momento.

## Alternativa: PC propia

Si algún día conviene hostear en la PC disponible (sin cold starts ni límites):

1. En la PC: Docker + este repo. Crear un `.env` en la raíz con `GOOGLE_CLIENT_ID`, `ADMIN_EMAILS` y `JWT_SECRET`, y ajustar el servicio `api` del `docker-compose.yml` a `ENV: prod` y `SEED: "false"`.
2. `docker compose --profile full up -d --build`.
3. Exponer el puerto 8080 con **Cloudflare Tunnel** (`cloudflared`): da HTTPS gratis sin abrir puertos del router.
4. Apuntar `VITE_API_URL` de Netlify a la URL del túnel.
5. Programar backups: `pg_dump` diario (p.ej. con el Programador de tareas) a un disco externo o a Google Drive.

En contra: depende de que la PC esté prendida y con conexión, y las actualizaciones corren por nuestra cuenta.
