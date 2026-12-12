package org.servidor;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HandlerType;
import io.javalin.json.JavalinJackson;
import org.auth.ServicioJwt;
import org.auth.VerificadorGoogle;
import org.modelo.Encuesta;
import org.serializadores.DatosEncuesta;
import org.serializadores.DatosEncuestaPublica;
import org.serializadores.EncuestaEditable;
import org.serializadores.Json;
import org.serializadores.Pedidos;
import org.servicio.ErrorDeNegocio;
import org.servicio.ServicioEncuestas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * API HTTP. Rutas:
 * <pre>
 * GET  /health                                     healthcheck / keep-alive
 * POST /api/auth/google                            ID token de Google → JWT de sesión
 * GET  /api/encuestas/{slug}                       definición pública (solo PUBLICADA)
 * POST /api/encuestas/{slug}/envios                responder (anónimo)
 * GET  /api/admin/encuestas                        listado
 * POST /api/admin/encuestas                        crear borrador
 * GET  /api/admin/encuestas/{id}                   ver
 * PUT  /api/admin/encuestas/{id}                   editar (solo borrador)
 * POST /api/admin/encuestas/{id}/publicar|cerrar|duplicar
 * PUT  /api/admin/encuestas/{id}/formato-export    cambiar CODIGO|TEXTO|AMBOS
 * GET  /api/admin/encuestas/{id}/respuestas.csv    descargar CSV
 * POST /api/admin/exportaciones                    descargar ZIP con varios CSV
 * </pre>
 * Todo /api/admin/* exige "Authorization: Bearer &lt;jwt&gt;" de un email incluido en ADMIN_EMAILS.
 */
public class EncuestaServer {

    private static final Logger LOG = LoggerFactory.getLogger(EncuestaServer.class);
    private static final String ATRIBUTO_EMAIL = "emailAdmin";
    /** Las encuestas grandes entran sobradas; frena cuerpos gigantes. */
    private static final long MAXIMO_CUERPO = 256 * 1024;

    private final ServicioEncuestas servicio;
    private final ServicioJwt jwt;
    private final VerificadorGoogle google;
    private final Predicate<String> esAdmin;
    private final List<String> origenesPermitidos;
    private final LimitadorDeEnvios limitador;
    private final int proxiesConfiables;

    /** Sin proxy delante (tests y desarrollo): la IP del cliente es la de la conexión. */
    public EncuestaServer(ServicioEncuestas servicio, ServicioJwt jwt, VerificadorGoogle google,
                          Predicate<String> esAdmin, List<String> origenesPermitidos, LimitadorDeEnvios limitador) {
        this(servicio, jwt, google, esAdmin, origenesPermitidos, limitador, 0);
    }

    /**
     * @param proxiesConfiables cantidad de proxies propios delante del backend que agregan
     *                          una entrada a {@code X-Forwarded-For} (1 en Render); ver
     *                          {@link #ipDelCliente(String, String, int)}
     */
    public EncuestaServer(ServicioEncuestas servicio, ServicioJwt jwt, VerificadorGoogle google,
                          Predicate<String> esAdmin, List<String> origenesPermitidos, LimitadorDeEnvios limitador,
                          int proxiesConfiables) {
        this.proxiesConfiables = proxiesConfiables;
        this.servicio = servicio;
        this.jwt = jwt;
        this.google = google;
        this.esAdmin = esAdmin;
        this.origenesPermitidos = origenesPermitidos;
        this.limitador = limitador;
    }

    public Javalin create() {
        Javalin app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(Json.MAPPER, false));
            config.http.maxRequestSize = MAXIMO_CUERPO;
            config.showJavalinBanner = false;
            config.bundledPlugins.enableCors(cors -> cors.addRule(regla -> {
                if (origenesPermitidos.isEmpty()) {
                    regla.anyHost();
                } else {
                    regla.allowHost(origenesPermitidos.get(0),
                            origenesPermitidos.subList(1, origenesPermitidos.size()).toArray(String[]::new));
                }
                regla.exposeHeader("Content-Disposition");
            }));
        });

        registrarErrores(app);

        app.get("/health", ctx -> ctx.result("ok"));
        app.post("/api/auth/google", this::login);

        app.get("/api/encuestas/{slug}", ctx ->
                ctx.json(DatosEncuestaPublica.desde(servicio.publica(ctx.pathParam("slug")))));
        app.post("/api/encuestas/{slug}/envios", this::recibirEnvio);

        app.beforeMatched("/api/admin/*", this::exigirAdmin);
        app.get("/api/admin/encuestas", ctx -> ctx.json(servicio.listar()));
        app.post("/api/admin/encuestas", ctx -> {
            Encuesta creada = servicio.crear(cuerpo(ctx, EncuestaEditable.class), ctx.attribute(ATRIBUTO_EMAIL));
            ctx.status(201).json(DatosEncuesta.desde(creada, 0));
        });
        app.get("/api/admin/encuestas/{id}", ctx -> responderEncuesta(ctx, servicio.buscar(id(ctx))));
        app.put("/api/admin/encuestas/{id}", ctx ->
                responderEncuesta(ctx, servicio.actualizar(id(ctx), cuerpo(ctx, EncuestaEditable.class))));
        app.post("/api/admin/encuestas/{id}/publicar", ctx -> responderEncuesta(ctx, servicio.publicar(id(ctx))));
        app.post("/api/admin/encuestas/{id}/cerrar", ctx -> responderEncuesta(ctx, servicio.cerrar(id(ctx))));
        app.post("/api/admin/encuestas/{id}/duplicar", ctx -> {
            Encuesta copia = servicio.duplicar(id(ctx), ctx.attribute(ATRIBUTO_EMAIL));
            ctx.status(201).json(DatosEncuesta.desde(copia, 0));
        });
        app.put("/api/admin/encuestas/{id}/formato-export", ctx -> responderEncuesta(ctx,
                servicio.cambiarFormatoExport(id(ctx), cuerpo(ctx, Pedidos.CambioFormato.class).formatoExport())));
        app.get("/api/admin/encuestas/{id}/respuestas.csv", this::descargarCsv);
        app.post("/api/admin/exportaciones", this::descargarZip);

        return app;
    }

    public void start(Javalin app, int puerto) {
        app.start(puerto);
    }

    // ---------- Handlers ----------

    private void login(Context ctx) {
        Pedidos.Login pedido = cuerpo(ctx, Pedidos.Login.class);
        String email = google.emailVerificado(pedido.credential()).orElse(null);
        if (email == null) {
            throw new NoAutorizado(401, "No se pudo verificar la cuenta de Google");
        }
        if (!esAdmin.test(email)) {
            throw new NoAutorizado(403, "La cuenta " + email + " no tiene permiso para administrar encuestas");
        }
        String token = jwt.emitir(email);
        ctx.json(new Pedidos.Sesion(token, email, jwt.vencimiento(java.time.Instant.now())));
    }

    private void recibirEnvio(Context ctx) {
        if (!limitador.permitir(ipDelCliente(ctx.header("X-Forwarded-For"), ctx.ip(), proxiesConfiables))) {
            ctx.status(429).json(new Pedidos.Error("Demasiados envíos seguidos. Probá de nuevo en un minuto.", null));
            return;
        }
        Pedidos.Envio pedido = cuerpo(ctx, Pedidos.Envio.class);
        if (pedido.website() != null && !pedido.website().isBlank()) {
            // Honeypot completado: es un bot. Se responde como si nada para no darle pistas.
            LOG.info("Envío descartado por honeypot");
            ctx.status(201);
            return;
        }
        servicio.registrarEnvio(ctx.pathParam("slug"), pedido);
        ctx.status(201);
    }

    private void responderEncuesta(Context ctx, Encuesta encuesta) {
        ctx.json(DatosEncuesta.desde(encuesta, servicio.cantidadDeEnvios(encuesta.id())));
    }

    private void descargarCsv(Context ctx) throws Exception {
        UUID id = id(ctx);
        Encuesta encuesta = servicio.buscar(id); // falla con 404 antes de empezar a escribir
        ctx.contentType("text/csv; charset=utf-8");
        ctx.header("Content-Disposition", "attachment; filename=\"" + ServicioEncuestas.nombreDeArchivo(encuesta) + "\"");
        Writer escritor = new OutputStreamWriter(ctx.outputStream(), StandardCharsets.UTF_8);
        servicio.exportarCsv(id, escritor);
        escritor.flush();
    }

    private void descargarZip(Context ctx) throws Exception {
        Pedidos.Exportacion pedido = cuerpo(ctx, Pedidos.Exportacion.class);
        // Se valida antes de poner los encabezados, para poder responder 400/404 limpio.
        List<Encuesta> encuestas = servicio.encuestasParaExportar(pedido.encuestaIds());
        ctx.contentType("application/zip");
        ctx.header("Content-Disposition", "attachment; filename=\"encuestas_" + LocalDate.now() + ".zip\"");
        servicio.exportarZip(encuestas, ctx.outputStream());
    }

    private void exigirAdmin(Context ctx) {
        if (ctx.method() == HandlerType.OPTIONS) {
            return; // preflight de CORS
        }
        String encabezado = ctx.header("Authorization");
        if (encabezado == null || !encabezado.startsWith("Bearer ")) {
            throw new NoAutorizado(401, "Falta iniciar sesión");
        }
        String email = jwt.email(encabezado.substring("Bearer ".length()).strip())
                .orElseThrow(() -> new NoAutorizado(401, "La sesión venció o no es válida"));
        // Se revisa en cada pedido: sacar un email de ADMIN_EMAILS corta el acceso al próximo deploy.
        if (!esAdmin.test(email)) {
            throw new NoAutorizado(403, "Sin permiso");
        }
        ctx.attribute(ATRIBUTO_EMAIL, email);
    }

    // ---------- Errores ----------

    private void registrarErrores(Javalin app) {
        app.exception(ErrorDeNegocio.NoEncontrada.class, (e, ctx) ->
                ctx.status(404).json(new Pedidos.Error(e.getMessage(), null)));
        app.exception(ErrorDeNegocio.Conflicto.class, (e, ctx) ->
                ctx.status(409).json(new Pedidos.Error(e.getMessage(), null)));
        app.exception(ErrorDeNegocio.DatosInvalidos.class, (e, ctx) ->
                ctx.status(400).json(new Pedidos.Error(e.getMessage(), e.errores())));
        app.exception(NoAutorizado.class, (e, ctx) ->
                ctx.status(e.estado).json(new Pedidos.Error(e.getMessage(), null)));
        app.exception(Exception.class, (e, ctx) -> {
            LOG.error("Error inesperado en {} {}", ctx.method(), ctx.path(), e);
            ctx.status(500).json(new Pedidos.Error("Error interno", null));
        });
    }

    /** 401 (no logueado / sesión inválida) o 403 (logueado pero sin permiso). */
    static final class NoAutorizado extends RuntimeException {
        final int estado;

        NoAutorizado(int estado, String mensaje) {
            super(mensaje);
            this.estado = estado;
        }
    }

    // ---------- Auxiliares ----------

    private static <T> T cuerpo(Context ctx, Class<T> tipo) {
        try {
            T valor = Json.MAPPER.readValue(ctx.body(), tipo);
            if (valor == null) {
                throw new ErrorDeNegocio.DatosInvalidos("Falta el cuerpo del pedido", null);
            }
            return valor;
        } catch (java.io.IOException e) {
            throw new ErrorDeNegocio.DatosInvalidos("El cuerpo del pedido no es JSON válido", null);
        }
    }

    private static UUID id(Context ctx) {
        try {
            return UUID.fromString(ctx.pathParam("id"));
        } catch (IllegalArgumentException e) {
            throw new ErrorDeNegocio.NoEncontrada("No existe la encuesta");
        }
    }

    /**
     * IP del cliente para el límite de envíos, resistente a {@code X-Forwarded-For} falsificado.
     *
     * <p>El cliente puede mandar el header con cualquier valor; cada proxy agrega al
     * <em>final</em> la IP desde la que recibió el pedido. Por eso solo son confiables las
     * últimas {@code proxiesConfiables} entradas: la que agregó el proxy más externo de los
     * nuestros es la N-ésima desde la derecha. La primera entrada (la de la izquierda) la
     * controla el cliente y no se usa nunca.
     *
     * @param reenviada         valor de X-Forwarded-For (puede ser null)
     * @param ipDirecta         IP de la conexión TCP
     * @param proxiesConfiables proxies propios delante del backend; 0 = no hay proxy
     * @return la IP a usar como clave del límite
     */
    public static String ipDelCliente(String reenviada, String ipDirecta, int proxiesConfiables) {
        if (proxiesConfiables <= 0 || reenviada == null || reenviada.isBlank()) {
            return ipDirecta;
        }
        String[] entradas = reenviada.split(",");
        int indice = Math.max(0, entradas.length - proxiesConfiables);
        String ip = entradas[indice].strip();
        return ip.isEmpty() ? ipDirecta : ip;
    }
}
