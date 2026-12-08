import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.*;
import org.serializadores.CreadorDeCSV;

public class TestCreadorDeCSV {
    @Test
    void Test01CrearCSVEncuestaConPreguntaAbierta() {
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{new Pregunta("¿Como te estas?")});
        encuesta_0.hacerPregunta().responder("bien");

        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void Test02CrearCSVEncuestaConDosPreguntaAbierta() {
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new Pregunta("¿Como te estas?"),
                new Pregunta("Numero de DNI")
        });
        encuesta_0.hacerPregunta().responder("bien");
        encuesta_0.hacerPregunta().responder("22222222");
        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void Test03CrearCSVEncuestaConPreguntaCerrada() {
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new PreguntaRespuestasCerradas("¿Completo el secundario?", new String[]{"si", "no"})
        });
        encuesta_0.hacerPregunta().responder("si");

        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void Test04CrearCSVEncuestaConPreguntaSemiCerradaSemiAbierta() {
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new PreguntaRespuestasCerradas("¿Que color prefiere?", new String[]{"Rojo", "Verde","Azul"})
        });
        encuesta_0.hacerPregunta().responder("Azul");

        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void Test05CrearCSVEncuestaConPreguntaSemiCerradaSemiAbierta() {
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new PreguntaSemiCerradaSemiAbierta("¿Que color prefiere?", new String[]{"Rojo", "Verde","Azul"})
        });
        encuesta_0.hacerPregunta().responder("Violeta");

        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void test06CrearCSVEncuestaConPreguntaRespuestaMultiple(){
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new PreguntaRespuestaMultiple("Marque las comidas que le gustan",
                        new String[]{"Milanesa","Pizza","Empanadas","Sopa","Hambuerguesa"})
        });

        var pregunta = encuesta_0.hacerPregunta() ;
        pregunta.responder("Pizza");
        pregunta.responder("Milanesa");

        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void test07CrearCSVEncuestaConPreguntaRespuestaMultiple(){
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new PreguntaRespuestaMultiple("Marque las comidas que le gustan",
                        new String[]{"Milanesa","Pizza","Empanadas","Sopa","Hambuerguesa"})
        });

        var pregunta = encuesta_0.hacerPregunta() ;
        pregunta.responder("Pizza");
        pregunta.responder("Milanesa");
        pregunta.responder("Ensalada");
        var csv = new CreadorDeCSV();
        Assertions.assertDoesNotThrow(() -> {csv.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }

    @Test
    void test08CrearCSVEncuestaConPreguntaRespuestaMultiple(){
        Encuesta encuesta_0 = new Encuesta(new Pregunta[]{
                new Pregunta("¿Como te estas?"),

                new PreguntaRespuestasCerradas("¿Completo el secundario?",
                        new String[]{"si", "no"}),

                new PreguntaSemiCerradaSemiAbierta("¿Que color prefiere?",
                        new String[]{"Rojo", "Verde","Azul"}),

                new PreguntaRespuestaMultiple("Marque las comidas que le gustan",
                        new String[]{"Milanesa","Pizza","Empanadas","Sopa","Hambuerguesa"})
        });

        var pregunta = encuesta_0.hacerPregunta() ;
        pregunta.responder("bien");

        pregunta = encuesta_0.hacerPregunta() ;
        pregunta.responder("si");

        pregunta = encuesta_0.hacerPregunta() ;
        pregunta.responder("Rojo");

        pregunta = encuesta_0.hacerPregunta() ;
        pregunta.responder("Pizza");
        pregunta.responder("Milanesa");
        pregunta.responder("Ensalada");


        Assertions.assertDoesNotThrow(() -> {CreadorDeCSV.crearPara(encuesta_0,"/home/maxinux/encuestaEJ.csv");});

    }
}
