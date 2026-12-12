import com.fasterxml.jackson.databind.JsonNode;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import okhttp3.Response;
import org.auth.ServicioJwt;
import org.guardador.GuardadorFalso;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelo.Encuesta;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;
import org.serializadores.Json;
import org.servicio.ServicioEncuestas;
import org.servidor.EncuestaServer;
import org.servidor.LimitadorDeEnvios;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** API de punta a punta, con almacenamiento en memoria (GuardadorFalso) y un Google falso. */
public class TestEncuestaServer {

    private static final String ADMIN = "admin@test.com";
    private static final String SECRETO = "un-secreto-de-por-lo-menos-32-caracteres!!";

    private RepositorioEncuestasEnMemoria repositorio;
    private GuardadorFalso guardador;
    private ServicioJwt jwt;
    private Javalin app;
    private Encuesta publicada;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioEncuestasEnMemoria();
        guardador = new GuardadorFalso();
        jwt = new ServicioJwt(SECRETO, Clock.systemUTC());
        ServicioEncuestas servicio = new ServicioEncuestas(repositorio, guardador, guardador, Clock.systemUTC());
        // Google falso: "token-admin" es del admin, "token-otro" de alguien sin permiso.
        Map<String, String> tokens = Map.of("token-admin", ADMIN, "token-otro", "otro@test.com");
        EncuestaServer server = new EncuestaServer(servicio, jwt, t -> Optional.ofNullable(tokens.get(t)),
                Set.of(ADMIN)::contains, List.of("http://localhost:5175"),
                new LimitadorDeEnvios(1000, Duration.ofMinutes(1), Clock.systemUTC()));
        app = server.create();
        publicada = Fixtures.publicada();
        repositorio.guardar(publicada);
    }

    private static JsonNode json(Response respuesta) throws IOException {
        return Json.MAPPER.readTree(respuesta.body().string());
    }

    private String bearer() {
        return "Bearer " + jwt.emitir(ADMIN);
    }

    private static Map<String, Object> envio(UUID clave) {
        return Map.of("idempotencyKey", clave, "respuestas", Fixtures.respuestasValidas());
    }

    private static Map<String, Object> encuestaNueva() {
        return Map.of("titulo", "Nueva", "formatoExport", "TEXTO", "preguntas", List.of(
                Map.of("tipo", "Abierta", "enunciado", "¿Edad?",
                        "reglas", Map.of("formato", "entero", "min", 0, "max", 150)),
                Map.of("tipo", "Cerrada", "enunciado", "¿Sexo?", "opciones", List.of(
                        Map.of("codigo", 1, "texto", "M"), Map.of("codigo", 2, "texto", "F")))));
    }

    // ---------- Público ----------

    @Test
    void health() {
        JavalinTest.test(app, (server, client) -> Assertions.assertEquals(200, client.get("/health").code()));
    }

    @Test
    void definicionPublicaDeUnaEncuestaPublicada() {
        JavalinTest.test(app, (server, client) -> {
            Response respuesta = client.get("/api/encuestas/" + publicada.slug());
            Assertions.assertEquals(200, respuesta.code());
            JsonNode cuerpo = json(respuesta);
            Assertions.assertEquals(5, cuerpo.get("preguntas").size());
            Assertions.assertEquals("Cerrada", cuerpo.get("preguntas").get(0).get("tipo").asText());
            Assertions.assertNull(cuerpo.get("creadaPor"), "No se expone el autor");
        });
    }

    @Test
    void borradorYCerradaNoSonVisibles() {
        Encuesta borrador = Fixtures.encuesta(EstadoEncuesta.BORRADOR, FormatoExport.CODIGO);
        Encuesta cerrada = Fixtures.encuesta(EstadoEncuesta.CERRADA, FormatoExport.CODIGO);
        repositorio.guardar(borrador);
        repositorio.guardar(cerrada);
        JavalinTest.test(app, (server, client) -> {
            Assertions.assertEquals(404, client.get("/api/encuestas/" + borrador.slug()).code());
            Assertions.assertEquals(404, client.get("/api/encuestas/" + cerrada.slug()).code());
            Assertions.assertEquals(404, client.get("/api/encuestas/no-existe").code());
            Assertions.assertEquals(404, client.post("/api/encuestas/" + cerrada.slug() + "/envios",
                    envio(UUID.randomUUID())).code());
        });
    }

    @Test
    void envioValidoSeGuardaUnaSolaVez() {
        JavalinTest.test(app, (server, client) -> {
            UUID clave = UUID.randomUUID();
            Assertions.assertEquals(201, client.post("/api/encuestas/" + publicada.slug() + "/envios", envio(clave)).code());
            // Doble click / reintento con la misma clave: no duplica.
            Assertions.assertEquals(201, client.post("/api/encuestas/" + publicada.slug() + "/envios", envio(clave)).code());
            Assertions.assertEquals(1, guardador.recibidos.size());
            Assertions.assertEquals(4, guardador.recibidos.get(0).respuestas().size());
        });
    }

    @Test
    void envioInvalidoDa400ConErroresPorPreguntaYNoGuarda() {
        JavalinTest.test(app, (server, client) -> {
            Map<String, Object> cuerpo = Map.of("idempotencyKey", UUID.randomUUID(), "respuestas", List.of(
                    Map.of("preguntaId", Fixtures.P_EDAD, "texto", "151")));
            Response respuesta = client.post("/api/encuestas/" + publicada.slug() + "/envios", cuerpo);
            Assertions.assertEquals(400, respuesta.code());
            JsonNode errores = json(respuesta).get("errores");
            Assertions.assertTrue(errores.has(Fixtures.P_EDAD.toString()));
            Assertions.assertTrue(errores.has(Fixtures.P_SEXO.toString()));
            Assertions.assertTrue(guardador.recibidos.isEmpty());
        });
    }

    @Test
    void jsonRotoDa400() {
        JavalinTest.test(app, (server, client) -> Assertions.assertEquals(400,
                client.post("/api/encuestas/" + publicada.slug() + "/envios", "{no es json").code()));
    }

    @Test
    void honeypotCompletadoNoGuardaPeroRespondeOk() {
        JavalinTest.test(app, (server, client) -> {
            Map<String, Object> bot = Map.of("idempotencyKey", UUID.randomUUID(),
                    "respuestas", Fixtures.respuestasValidas(), "website", "http://spam");
            Assertions.assertEquals(201, client.post("/api/encuestas/" + publicada.slug() + "/envios", bot).code());
            Assertions.assertTrue(guardador.recibidos.isEmpty());
        });
    }

    @Test
    void enviosConcurrentesNoSeMezclan() {
        JavalinTest.test(app, (server, client) -> {
            ExecutorService pool = Executors.newFixedThreadPool(8);
            List<Future<Integer>> resultados = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                resultados.add(pool.submit(() ->
                        client.post("/api/encuestas/" + publicada.slug() + "/envios", envio(UUID.randomUUID())).code()));
            }
            for (Future<Integer> resultado : resultados) {
                Assertions.assertEquals(201, resultado.get());
            }
            pool.shutdown();
            Assertions.assertEquals(40, guardador.recibidos.size());
            guardador.recibidos.forEach(e -> Assertions.assertEquals(4, e.respuestas().size()));
        });
    }

    @Test
    void limiteDeEnviosPorIp() {
        ServicioEncuestas servicio = new ServicioEncuestas(repositorio, guardador, guardador, Clock.systemUTC());
        Javalin limitada = new EncuestaServer(servicio, jwt, t -> Optional.empty(), e -> false, List.of(),
                new LimitadorDeEnvios(2, Duration.ofMinutes(1), Clock.systemUTC())).create();
        JavalinTest.test(limitada, (server, client) -> {
            String ruta = "/api/encuestas/" + publicada.slug() + "/envios";
            Assertions.assertEquals(201, client.post(ruta, envio(UUID.randomUUID())).code());
            Assertions.assertEquals(201, client.post(ruta, envio(UUID.randomUUID())).code());
            Assertions.assertEquals(429, client.post(ruta, envio(UUID.randomUUID())).code());
        });
    }

    @Test
    void ipDelClienteNoConfiaEnLoQueManda() {
        // Sin proxy: siempre la IP de la conexión, aunque mande el header.
        Assertions.assertEquals("10.0.0.9", EncuestaServer.ipDelCliente("1.1.1.1", "10.0.0.9", 0));
        // Con 1 proxy (Render): la última entrada, que agregó el proxy.
        Assertions.assertEquals("200.1.2.3", EncuestaServer.ipDelCliente("200.1.2.3", "10.0.0.9", 1));
        Assertions.assertEquals("200.1.2.3",
                EncuestaServer.ipDelCliente("1.1.1.1, 2.2.2.2, 200.1.2.3", "10.0.0.9", 1),
                "Las entradas falsas que agrega el cliente a la izquierda se ignoran");
        Assertions.assertEquals("200.1.2.3",
                EncuestaServer.ipDelCliente("9.9.9.9, 200.1.2.3, 172.16.0.1", "10.0.0.9", 2));
        Assertions.assertEquals("10.0.0.9", EncuestaServer.ipDelCliente(null, "10.0.0.9", 1));
    }

    // ---------- Auth ----------

    @Test
    void loginConGoogleDevuelveSesionSoloAlAdmin() {
        JavalinTest.test(app, (server, client) -> {
            Response ok = client.post("/api/auth/google", Map.of("credential", "token-admin"));
            Assertions.assertEquals(200, ok.code());
            String token = json(ok).get("token").asText();
            Assertions.assertEquals(Optional.of(ADMIN), jwt.email(token));

            Assertions.assertEquals(403, client.post("/api/auth/google", Map.of("credential", "token-otro")).code());
            Assertions.assertEquals(401, client.post("/api/auth/google", Map.of("credential", "falso")).code());
        });
    }

    @Test
    void adminSinTokenDa401YConTokenDeOtroDa403() {
        JavalinTest.test(app, (server, client) -> {
            Assertions.assertEquals(401, client.get("/api/admin/encuestas").code());
            Assertions.assertEquals(401, client.get("/api/admin/encuestas",
                    r -> r.header("Authorization", "Bearer basura")).code());
            String deOtro = "Bearer " + jwt.emitir("otro@test.com");
            Assertions.assertEquals(403, client.get("/api/admin/encuestas",
                    r -> r.header("Authorization", deOtro)).code());
        });
    }

    // ---------- Admin ----------

    @Test
    void crearEditarPublicarCerrarYDuplicar() {
        JavalinTest.test(app, (server, client) -> {
            Response creada = client.post("/api/admin/encuestas", encuestaNueva(), r -> r.header("Authorization", bearer()));
            Assertions.assertEquals(201, creada.code());
            JsonNode cuerpo = json(creada);
            String id = cuerpo.get("id").asText();
            Assertions.assertEquals("BORRADOR", cuerpo.get("estado").asText());
            Assertions.assertEquals("P1", cuerpo.get("preguntas").get(0).get("codigo").asText(), "Código por defecto");
            Assertions.assertEquals(10, cuerpo.get("slug").asText().length());

            String ruta = "/api/admin/encuestas/" + id;
            Assertions.assertEquals(200, client.put(ruta, encuestaNueva(), r -> r.header("Authorization", bearer())).code());
            Assertions.assertEquals(200, client.post(ruta + "/publicar", null, r -> r.header("Authorization", bearer())).code());
            // Publicada no se edita
            Assertions.assertEquals(409, client.put(ruta, encuestaNueva(), r -> r.header("Authorization", bearer())).code());
            // pero el formato de export sí se puede cambiar
            Assertions.assertEquals(200, client.put(ruta + "/formato-export", Map.of("formatoExport", "AMBOS"),
                    r -> r.header("Authorization", bearer())).code());
            Assertions.assertEquals(200, client.post(ruta + "/cerrar", null, r -> r.header("Authorization", bearer())).code());
            Assertions.assertEquals(409, client.post(ruta + "/cerrar", null, r -> r.header("Authorization", bearer())).code());
            // Reabrir
            Assertions.assertEquals(200, client.post(ruta + "/publicar", null, r -> r.header("Authorization", bearer())).code());

            Response copia = client.post(ruta + "/duplicar", null, r -> r.header("Authorization", bearer()));
            Assertions.assertEquals(201, copia.code());
            Assertions.assertEquals("BORRADOR", json(copia).get("estado").asText());

            JsonNode listado = json(client.get("/api/admin/encuestas", r -> r.header("Authorization", bearer())));
            Assertions.assertEquals(3, listado.size()); // la del fixture + la nueva + la copia
        });
    }

    @Test
    void editarConIdsDePreguntaAjenosGeneraIdsNuevos() {
        JavalinTest.test(app, (server, client) -> {
            JsonNode creada = json(client.post("/api/admin/encuestas", encuestaNueva(),
                    r -> r.header("Authorization", bearer())));
            String id = creada.get("id").asText();
            String idPropio = creada.get("preguntas").get(0).get("id").asText();
            // Una pregunta conserva su id; la otra trae un id de otra encuesta (la del fixture).
            Map<String, Object> edicion = Map.of("titulo", "Editada", "preguntas", List.of(
                    Map.of("id", idPropio, "tipo", "Abierta", "enunciado", "¿Edad?"),
                    Map.of("id", Fixtures.P_SEXO, "tipo", "Abierta", "enunciado", "¿Nombre?")));
            JsonNode editada = json(client.put("/api/admin/encuestas/" + id, edicion,
                    r -> r.header("Authorization", bearer())));
            Assertions.assertEquals(idPropio, editada.get("preguntas").get(0).get("id").asText());
            Assertions.assertNotEquals(Fixtures.P_SEXO.toString(), editada.get("preguntas").get(1).get("id").asText());
        });
    }

    @Test
    void definicionInvalidaDa400() {
        JavalinTest.test(app, (server, client) -> {
            Map<String, Object> mala = Map.of("titulo", "", "preguntas", List.of(
                    Map.of("tipo", "Inventado", "enunciado", "x")));
            Assertions.assertEquals(400, client.post("/api/admin/encuestas", mala,
                    r -> r.header("Authorization", bearer())).code());
            Map<String, Object> cerradaSinOpciones = Map.of("titulo", "T", "preguntas", List.of(
                    Map.of("tipo", "Cerrada", "enunciado", "x")));
            Response respuesta = client.post("/api/admin/encuestas", cerradaSinOpciones,
                    r -> r.header("Authorization", bearer()));
            Assertions.assertEquals(400, respuesta.code());
            Assertions.assertTrue(json(respuesta).get("errores").size() > 0);
        });
    }

    @Test
    void descargaCsv() {
        JavalinTest.test(app, (server, client) -> {
            client.post("/api/encuestas/" + publicada.slug() + "/envios", envio(UUID.randomUUID()));
            Response csv = client.get("/api/admin/encuestas/" + publicada.id() + "/respuestas.csv",
                    r -> r.header("Authorization", bearer()));
            Assertions.assertEquals(200, csv.code());
            Assertions.assertTrue(csv.header("Content-Disposition").contains(".csv"));
            String texto = csv.body().string();
            Assertions.assertTrue(texto.contains("P1,P2,P5,P5_otro,P6,P6_otro,P7"));
            Assertions.assertEquals(2, texto.strip().split("\r\n").length);
        });
    }

    @Test
    void descargaZipConUnCsvPorEncuesta() {
        Encuesta otra = Fixtures.publicada();
        repositorio.guardar(otra);
        JavalinTest.test(app, (server, client) -> {
            Response zip = client.post("/api/admin/exportaciones",
                    Map.of("encuestaIds", List.of(publicada.id(), otra.id())), r -> r.header("Authorization", bearer()));
            Assertions.assertEquals(200, zip.code());
            List<String> nombres = new ArrayList<>();
            try (ZipInputStream entrada = new ZipInputStream(new ByteArrayInputStream(zip.body().bytes()))) {
                ZipEntry entrada1;
                while ((entrada1 = entrada.getNextEntry()) != null) {
                    nombres.add(entrada1.getName());
                }
            }
            Assertions.assertEquals(List.of("encuesta-de-prueba_" + publicada.slug() + ".csv",
                    "encuesta-de-prueba_" + otra.slug() + ".csv"), nombres);

            Assertions.assertEquals(400, client.post("/api/admin/exportaciones", Map.of("encuestaIds", List.of()),
                    r -> r.header("Authorization", bearer())).code());
            Assertions.assertEquals(404, client.post("/api/admin/exportaciones",
                    Map.of("encuestaIds", List.of(UUID.randomUUID())), r -> r.header("Authorization", bearer())).code());
        });
    }
}
