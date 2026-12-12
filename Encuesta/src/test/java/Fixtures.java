import org.modelo.Encuesta;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;
import org.modelo.Opcion;
import org.modelo.Pregunta;
import org.modelo.PreguntaRespuestaMultiple;
import org.modelo.PreguntaRespuestasCerradas;
import org.modelo.PreguntaSemiCerradaSemiAbierta;
import org.modelo.PreguntaSemiMultiple;
import org.modelo.ValorRespuesta;
import org.modelo.reglas.ReglasPregunta;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Encuestas de ejemplo para los tests (una con los 5 tipos, parecida al piloto). */
final class Fixtures {

    static final UUID P_SEXO = UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID P_EDAD = UUID.fromString("00000000-0000-0000-0000-000000000002");
    static final UUID P_IDEOLOGIA = UUID.fromString("00000000-0000-0000-0000-000000000003");
    static final UUID P_REDES = UUID.fromString("00000000-0000-0000-0000-000000000004");
    static final UUID P_COLORES = UUID.fromString("00000000-0000-0000-0000-000000000005");

    static final Instant AHORA = Instant.parse("2026-12-12T15:00:00Z");

    private Fixtures() {
    }

    static ReglasPregunta reglasEdad() {
        return new ReglasPregunta("entero", BigDecimal.ZERO, BigDecimal.valueOf(150), null, null, null, null,
                null, null, null);
    }

    static ReglasPregunta reglasSelecciones(Integer min, Integer max) {
        return new ReglasPregunta(null, null, null, null, null, null, null, min, max, 100);
    }

    static List<Pregunta> preguntasDeLosCincoTipos() {
        return List.of(
                new PreguntaRespuestasCerradas(P_SEXO, "P1", "¿Cuál es su sexo?", true,
                        List.of(new Opcion(1, "Masculino", false), new Opcion(2, "Femenino", false),
                                new Opcion(3, "X", false)), null),
                new Pregunta(P_EDAD, "P2", "¿Cuál es su edad?", true, reglasEdad()),
                new PreguntaSemiCerradaSemiAbierta(P_IDEOLOGIA, "P5", "¿Qué ideología lo representa?", true,
                        List.of(new Opcion(1, "Peronismo", false), new Opcion(5, "Otro", true),
                                new Opcion(6, "Ninguna", false)), reglasSelecciones(null, null)),
                new PreguntaSemiMultiple(P_REDES, "P6", "¿Qué redes usa?", true,
                        List.of(new Opcion(1, "Facebook", false), new Opcion(2, "Instagram", false),
                                new Opcion(5, "Otra", true)), reglasSelecciones(1, null)),
                new PreguntaRespuestaMultiple(P_COLORES, "P7", "Colores, preferidos", false,
                        List.of(new Opcion(1, "Rojo", false), new Opcion(2, "Azul, claro", false),
                                new Opcion(3, "Verde", false)), reglasSelecciones(null, 2)));
    }

    static Encuesta encuesta(EstadoEncuesta estado, FormatoExport formato) {
        return new Encuesta(UUID.randomUUID(), "slug" + UUID.randomUUID().toString().substring(0, 6),
                "Encuesta de prueba", "", estado, formato, AHORA,
                estado == EstadoEncuesta.BORRADOR ? null : AHORA, "admin@test.com", preguntasDeLosCincoTipos());
    }

    static Encuesta publicada() {
        return encuesta(EstadoEncuesta.PUBLICADA, FormatoExport.CODIGO);
    }

    /** Un envío válido para encuesta(): masculino, 30 años, "Otro: Libertario", Instagram + Otra. */
    static List<ValorRespuesta> respuestasValidas() {
        return List.of(
                new ValorRespuesta(P_SEXO, List.of(1), null),
                new ValorRespuesta(P_EDAD, null, "30"),
                new ValorRespuesta(P_IDEOLOGIA, List.of(5), "Libertario"),
                new ValorRespuesta(P_REDES, List.of(5, 2), "Mastodon"));
    }
}
