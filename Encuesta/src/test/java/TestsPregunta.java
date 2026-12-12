import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.Opcion;
import org.modelo.Pregunta;
import org.modelo.PreguntaRespuestaMultiple;
import org.modelo.PreguntaRespuestasCerradas;
import org.modelo.PreguntaSemiCerradaSemiAbierta;
import org.modelo.PreguntaSemiMultiple;
import org.modelo.Respuesta;
import org.modelo.ValorRespuesta;
import org.modelo.reglas.ReglasPregunta;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Validación y normalización de cada tipo de pregunta. */
public class TestsPregunta {

    private static final UUID ID = UUID.randomUUID();
    private static final List<Opcion> MSX = List.of(new Opcion(1, "M", false), new Opcion(2, "F", false),
            new Opcion(3, "X", false));

    private static ValorRespuesta texto(String texto) {
        return new ValorRespuesta(ID, null, texto);
    }

    private static ValorRespuesta opciones(String texto, Integer... codigos) {
        return new ValorRespuesta(ID, List.of(codigos), texto);
    }

    private static ReglasPregunta reglas(String formato, Integer min, Integer max) {
        return new ReglasPregunta(formato, min == null ? null : BigDecimal.valueOf(min),
                max == null ? null : BigDecimal.valueOf(max), null, null, null, null, null, null, null);
    }

    // ---------- Abierta ----------

    @Test
    void abiertaObligatoriaSinResponderFalla() {
        Pregunta pregunta = new Pregunta(ID, "P1", "Nombre", true, null);
        Assertions.assertFalse(pregunta.validar(null).isEmpty());
        Assertions.assertFalse(pregunta.validar(texto("   ")).isEmpty());
    }

    @Test
    void abiertaOpcionalSinResponderEsValida() {
        Pregunta pregunta = new Pregunta(ID, "P1", "Comentarios", false, null);
        Assertions.assertTrue(pregunta.validar(null).isEmpty());
    }

    @Test
    void edadAceptaLosBordesYRechazaFueraDeRango() {
        Pregunta edad = new Pregunta(ID, "P2", "Edad", true, reglas("entero", 0, 150));
        Assertions.assertTrue(edad.validar(texto("0")).isEmpty());
        Assertions.assertTrue(edad.validar(texto("150")).isEmpty());
        Assertions.assertFalse(edad.validar(texto("-1")).isEmpty());
        Assertions.assertFalse(edad.validar(texto("151")).isEmpty());
        Assertions.assertFalse(edad.validar(texto("abc")).isEmpty());
        Assertions.assertFalse(edad.validar(texto("30.5")).isEmpty());
    }

    @Test
    void dniRechazaPuntosYLetras() {
        Pregunta dni = new Pregunta(ID, "P3", "DNI", true, reglas("entero", 1_000_000, 99_999_999));
        Assertions.assertTrue(dni.validar(texto("30123456")).isEmpty());
        Assertions.assertFalse(dni.validar(texto("30.123.456")).isEmpty());
        Assertions.assertFalse(dni.validar(texto("30123456A")).isEmpty());
        Assertions.assertFalse(dni.validar(texto("999")).isEmpty());
    }

    @Test
    void decimalAceptaComaOPunto() {
        Pregunta altura = new Pregunta(ID, "P4", "Altura", true, reglas("decimal", 0, 3));
        Assertions.assertTrue(altura.validar(texto("1,75")).isEmpty());
        Assertions.assertTrue(altura.validar(texto("1.75")).isEmpty());
        Assertions.assertEquals(new BigDecimal("1.75"), altura.normalizar(texto("1,75")).numero());
    }

    @Test
    void emailYRegex() {
        Pregunta email = new Pregunta(ID, "P5", "Email", true, reglas("email", null, null));
        Assertions.assertTrue(email.validar(texto("ana@mail.com")).isEmpty());
        Assertions.assertFalse(email.validar(texto("ana@")).isEmpty());

        ReglasPregunta soloCodigoPostal = new ReglasPregunta("regex", null, null, null, null, "[A-Z]\\d{4}[A-Z]{3}",
                null, null, null, null);
        Pregunta cp = new Pregunta(ID, "P6", "CP", true, soloCodigoPostal);
        Assertions.assertTrue(cp.validar(texto("C1425ABC")).isEmpty());
        Assertions.assertFalse(cp.validar(texto("1425")).isEmpty());
    }

    @Test
    void mensajeDeErrorPropioReemplazaAlGenerico() {
        ReglasPregunta reglas = new ReglasPregunta("entero", null, null, null, null, null, "Poné tu edad",
                null, null, null);
        Pregunta edad = new Pregunta(ID, "P2", "Edad", true, reglas);
        Assertions.assertEquals(List.of("Poné tu edad"), edad.validar(texto("x")));
    }

    @Test
    void abiertaNumericaGuardaElNumero() {
        Pregunta edad = new Pregunta(ID, "P2", "Edad", true, reglas("entero", 0, 150));
        Respuesta respuesta = edad.normalizar(texto(" 42 "));
        Assertions.assertEquals("42", respuesta.texto());
        Assertions.assertEquals(new BigDecimal("42"), respuesta.numero());
    }

    // ---------- Cerrada ----------

    @Test
    void cerradaAceptaUnaOpcionExistente() {
        Pregunta pregunta = new PreguntaRespuestasCerradas(ID, "P1", "Sexo", true, MSX, null);
        Assertions.assertTrue(pregunta.validar(opciones(null, 2)).isEmpty());
    }

    @Test
    void cerradaRechazaOpcionInexistenteOVarias() {
        Pregunta pregunta = new PreguntaRespuestasCerradas(ID, "P1", "Sexo", true, MSX, null);
        Assertions.assertFalse(pregunta.validar(opciones(null, 9)).isEmpty());
        Assertions.assertFalse(pregunta.validar(opciones(null, 1, 2)).isEmpty());
        Assertions.assertFalse(pregunta.validar(opciones(null)).isEmpty());
    }

    @Test
    void cerradaNoPuedeTenerOpcionesQueAbrenTexto() {
        Pregunta pregunta = new PreguntaRespuestasCerradas(ID, "P1", "Sexo", true,
                List.of(new Opcion(1, "A", false), new Opcion(2, "Otro", true)), null);
        Assertions.assertFalse(pregunta.validarDefinicion().isEmpty());
    }

    @Test
    void definicionRechazaCodigosRepetidosYPocasOpciones() {
        Pregunta repetidos = new PreguntaRespuestasCerradas(ID, "P1", "X", true,
                List.of(new Opcion(1, "A", false), new Opcion(1, "B", false)), null);
        Pregunta unaSola = new PreguntaRespuestasCerradas(ID, "P1", "X", true, List.of(new Opcion(1, "A", false)), null);
        Assertions.assertFalse(repetidos.validarDefinicion().isEmpty());
        Assertions.assertFalse(unaSola.validarDefinicion().isEmpty());
    }

    // ---------- Semi-cerrada ----------

    private static final List<Opcion> IDEOLOGIAS = List.of(new Opcion(1, "Peronismo", false),
            new Opcion(5, "Otro", true), new Opcion(6, "Ninguna", false));

    @Test
    void semiCerradaOtroExigeCual() {
        Pregunta pregunta = new PreguntaSemiCerradaSemiAbierta(ID, "P5", "Ideología", true, IDEOLOGIAS, null);
        Assertions.assertFalse(pregunta.validar(opciones(null, 5)).isEmpty());
        Assertions.assertFalse(pregunta.validar(opciones("  ", 5)).isEmpty());
        Assertions.assertTrue(pregunta.validar(opciones("Libertario", 5)).isEmpty());
    }

    @Test
    void semiCerradaOpcionNormalIgnoraElTexto() {
        Pregunta pregunta = new PreguntaSemiCerradaSemiAbierta(ID, "P5", "Ideología", true, IDEOLOGIAS, null);
        Assertions.assertTrue(pregunta.validar(opciones("basura", 6)).isEmpty());
        Assertions.assertNull(pregunta.normalizar(opciones("basura", 6)).texto());
    }

    @Test
    void semiCerradaRespetaMaxLargoOtro() {
        ReglasPregunta reglas = new ReglasPregunta(null, null, null, null, null, null, null, null, null, 5);
        Pregunta pregunta = new PreguntaSemiCerradaSemiAbierta(ID, "P5", "Ideología", true, IDEOLOGIAS, reglas);
        Assertions.assertFalse(pregunta.validar(opciones("demasiado largo", 5)).isEmpty());
    }

    // ---------- Múltiple y semi-múltiple ----------

    @Test
    void multipleRespetaMinimoYMaximo() {
        ReglasPregunta reglas = new ReglasPregunta(null, null, null, null, null, null, null, 2, 2, null);
        Pregunta pregunta = new PreguntaRespuestaMultiple(ID, "P7", "Dos colores", true, MSX, reglas);
        Assertions.assertFalse(pregunta.validar(opciones(null, 1)).isEmpty());
        Assertions.assertTrue(pregunta.validar(opciones(null, 1, 3)).isEmpty());
        Assertions.assertFalse(pregunta.validar(opciones(null, 1, 2, 3)).isEmpty());
        Assertions.assertFalse(pregunta.validar(opciones(null, 1, 1)).isEmpty());
    }

    @Test
    void multipleGuardaEnElOrdenDeLasOpciones() {
        Pregunta pregunta = new PreguntaRespuestaMultiple(ID, "P7", "Colores", true, MSX, null);
        Assertions.assertEquals(List.of(1, 3), pregunta.normalizar(opciones(null, 3, 1)).opciones());
    }

    @Test
    void semiMultipleConOtraExigeCual() {
        List<Opcion> redes = List.of(new Opcion(1, "Facebook", false), new Opcion(5, "Otra", true));
        Pregunta pregunta = new PreguntaSemiMultiple(ID, "P6", "Redes", true, redes, null);
        Assertions.assertTrue(pregunta.validar(opciones(null, 1)).isEmpty());
        Assertions.assertFalse(pregunta.validar(opciones(null, 1, 5)).isEmpty());
        Respuesta respuesta = pregunta.normalizar(opciones("Mastodon", 5, 1));
        Assertions.assertEquals(List.of(1, 5), respuesta.opciones());
        Assertions.assertEquals("Mastodon", respuesta.texto());
    }
}
