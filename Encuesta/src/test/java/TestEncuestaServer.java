import io.javalin.testtools.JavalinTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.*;
import org.servidor.*;
public class TestEncuestaServer {
    Encuesta encuesta_1 = new Encuesta(new Pregunta[]{new Pregunta("Pregunta1"),
                                                      new PreguntaRespuestasCerradas("Pregunta2",new String[]{"q","w"}),
                                                      new PreguntaSemiCerradaSemiAbierta("Pregunta3",new String[]{"q"}),
                                                      new PreguntaRespuestaMultiple("Pregunta4",new String[]{"q"})
    });

    EncuestaServer server = new EncuestaServer(encuesta_1);

    @Test
    void test01DebeResponderOkAlPedirPreguntas() {
        JavalinTest.test(server.create(), (app, client) -> {
            var response = client.get("/api/preguntas");
            Assertions.assertEquals(200,response.code());
        });
    }

    @Test
    void debeRetornarAlMenosUnaPregunta() {
        JavalinTest.test(server.create(), (app, client) -> {
            var response = client.get("/api/preguntas");
            Assertions.assertFalse(response.body().string().isEmpty());
        });
    }

    @Test
    void test02DebeRetonarFormatoJSON(){
        JavalinTest.test(server.create(), (app, client) -> {
            var response = client.get("/api/preguntas");
            var cuerpoJSON = response.body().string();
            Assertions.assertTrue(cuerpoJSON.startsWith("[")
                                && cuerpoJSON.endsWith("]"));
        });
    }
    @Test
    void test03DebencoinsudirLasPreguntas(){
        JavalinTest.test(server.create(), (app, client) -> {
            var response = client.get("/api/preguntas");
            var cuerpoJSON = response.body().string();
            Assertions.assertTrue(cuerpoJSON.contains("Pregunta1")
                    && cuerpoJSON.contains("Pregunta2"));
        });
    }
    @Test
    void test031DebencoinsudirLasPreguntas(){
        JavalinTest.test(server.create(), (app, client) -> {
            var response = client.get("/api/preguntas");
            var cuerpoJSON = response.body().string();
            Assertions.assertTrue(cuerpoJSON.contains("Abierta")
                    && cuerpoJSON.contains("Cerrada")
                    && cuerpoJSON.contains("Semi-Cerrada")
                    && cuerpoJSON.contains("Multiple")
            );
        });
    }
    @Test
    void test04DebeAceptarRespuestasDelUsuario() {
        JavalinTest.test(server.create(), (app, client) -> {
            String body = "{\"respuesta\": \"hola\"}";

            var response = client.post("/api/responder", body);

            Assertions.assertEquals(201,response.code());
        });
    }

    @Test
    void test05DebeGuardarLaRespuestaDelUsuario() {
        JavalinTest.test(server.create(), (app, client) -> {
            client.post("/api/responder", "{\"respuesta\": \"hola\"}");

            var response = client.get("/api/respuestas");
            String body = response.body().string();

            Assertions.assertEquals(201,response.code());
        });
    }

    @Test
    void test06DebeGuardarLaRespuestaDelUsuario() {
        JavalinTest.test(server.create(), (app, client) -> {
            client.post("/api/responder", "[{\"respuesta\": \"bien\"}]");

            var response = client.get("/api/respuestas");
            String body = response.body().string();

            Assertions.assertEquals(201,response.code());
        });
    }

    @Test
    void test07DebeGuardarLaRespuestasDelUsuario() {
        JavalinTest.test(server.create(), (app, client) -> {
            var res_enviada = "[{\"respuesta\": \"bien\"},{\"respuesta\": 1\"}]";
            client.post("/api/responder", res_enviada);

            var response = client.get("/api/respuestas");
            String body = response.body().string();

            Assertions.assertEquals(201,response.code());
        });
    }
}
