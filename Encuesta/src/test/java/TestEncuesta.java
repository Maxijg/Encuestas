import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.Encuesta;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;
import org.modelo.Pregunta;
import org.modelo.Respuesta;
import org.modelo.ValorRespuesta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Validación de envíos completos y de la definición de una encuesta. */
public class TestEncuesta {

    @Test
    void envioValidoNoTieneErrores() {
        Assertions.assertEquals(Map.of(), Fixtures.publicada().validar(Fixtures.respuestasValidas()));
    }

    @Test
    void faltanObligatoriasDaErrorPorPregunta() {
        Map<String, List<String>> errores = Fixtures.publicada().validar(List.of());
        Assertions.assertTrue(errores.containsKey(Fixtures.P_SEXO.toString()));
        Assertions.assertTrue(errores.containsKey(Fixtures.P_EDAD.toString()));
        // P7 no es obligatoria
        Assertions.assertFalse(errores.containsKey(Fixtures.P_COLORES.toString()));
    }

    @Test
    void preguntaDeOtraEncuestaEsErrorGeneral() {
        List<ValorRespuesta> valores = new ArrayList<>(Fixtures.respuestasValidas());
        valores.add(new ValorRespuesta(UUID.randomUUID(), List.of(1), null));
        Assertions.assertTrue(Fixtures.publicada().validar(valores).containsKey(Encuesta.ERROR_GENERAL));
    }

    @Test
    void preguntaRespondidaDosVecesEsError() {
        List<ValorRespuesta> valores = new ArrayList<>(Fixtures.respuestasValidas());
        valores.add(new ValorRespuesta(Fixtures.P_SEXO, List.of(2), null));
        Assertions.assertTrue(Fixtures.publicada().validar(valores).containsKey(Fixtures.P_SEXO.toString()));
    }

    @Test
    void normalizarOmiteLasNoRespondidas() {
        List<Respuesta> respuestas = Fixtures.publicada().normalizar(Fixtures.respuestasValidas());
        Assertions.assertEquals(4, respuestas.size());
        Assertions.assertTrue(respuestas.stream().noneMatch(r -> r.preguntaId().equals(Fixtures.P_COLORES)));
    }

    @Test
    void definicionDetectaCodigosDePreguntaRepetidos() {
        List<Pregunta> preguntas = List.of(
                new Pregunta(UUID.randomUUID(), "P1", "Uno", true, null),
                new Pregunta(UUID.randomUUID(), "p1", "Dos", true, null));
        Encuesta encuesta = new Encuesta(UUID.randomUUID(), "s", "Título", "", EstadoEncuesta.BORRADOR,
                FormatoExport.CODIGO, Fixtures.AHORA, null, null, preguntas);
        Assertions.assertFalse(encuesta.validarDefinicion().isEmpty());
    }

    @Test
    void definicionExigeTitulo() {
        Encuesta sinTitulo = new Encuesta(UUID.randomUUID(), "s", " ", "", EstadoEncuesta.BORRADOR,
                FormatoExport.CODIGO, Fixtures.AHORA, null, null, List.of());
        Assertions.assertFalse(sinTitulo.validarDefinicion().isEmpty());
    }

    @Test
    void duplicarDaUnBorradorConIdsNuevos() {
        Encuesta original = Fixtures.publicada();
        Encuesta copia = original.duplicar(UUID.randomUUID(), "otro", Fixtures.AHORA, "yo");
        Assertions.assertEquals(EstadoEncuesta.BORRADOR, copia.estado());
        Assertions.assertNull(copia.publicadaEn());
        Assertions.assertEquals(original.preguntas().size(), copia.preguntas().size());
        for (int i = 0; i < copia.preguntas().size(); i++) {
            Assertions.assertNotEquals(original.preguntas().get(i).id(), copia.preguntas().get(i).id());
            Assertions.assertEquals(original.preguntas().get(i).codigo(), copia.preguntas().get(i).codigo());
            Assertions.assertEquals(original.preguntas().get(i).tipo(), copia.preguntas().get(i).tipo());
        }
    }
}
