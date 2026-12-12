
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import org.guardador.GoogleSheetsGuardador;
import org.guardador.GuardadorDeRespuestas;
import org.guardador.GuardadorFalso;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.*;
import org.servidor.EncuestaServer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class TestGuardardorDeRespuestas {
    // en el test
    Encuesta encuesta = new Encuesta(new Pregunta[]{
            new PreguntaRespuestasCerradas("¿Cúal es su sexo (como figura en el DNI)?", new String[]{"M","F","X"}),
            new Pregunta("¿Cuál es su edad (en años cumplidos)?"),

    });


    @Test
    void debeEnviarElCsvPorPost() throws Exception {
        AtomicReference<String> recibido = new AtomicReference<>();
        Javalin falso = Javalin.create()
                .post("/", ctx -> { recibido.set(ctx.body()); ctx.result("ok"); })
                .start(0);   // puerto libre automático

        GoogleSheetsGuardador guardador =
                new GoogleSheetsGuardador("http://localhost:" + falso.port() + "/");

        guardador.enviarCsv("1,26\n");

        Assertions.assertEquals("1,26\n", recibido.get());
        falso.stop();
    }
}
