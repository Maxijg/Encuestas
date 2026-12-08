import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.*;
import org.serializadores.DatosPregunta;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TestEncuesta {
    @Test
    public void test01EncuestaRespondoPrimeraPregunta(){
        Pregunta[] preguntas = {new Pregunta("")};

        Encuesta encuesta_1 = new Encuesta(preguntas);

        Assertions.assertDoesNotThrow(()->{
            Pregunta primeraPregunta = encuesta_1.hacerPregunta();
            primeraPregunta.responder("");
        });
    }

    @Test
    public void test02EncuestaResponderVariasPreguntas(){
        Pregunta[] preguntas = {new Pregunta(""),new Pregunta("")};

        Encuesta encuesta_1 = new Encuesta(preguntas);

        Assertions.assertDoesNotThrow(()->{
            Pregunta primeraPregunta = encuesta_1.hacerPregunta();
            primeraPregunta.responder("");
            Pregunta siguientePregunta = encuesta_1.hacerPregunta();
            siguientePregunta.responder("adasdad");
        });
    }

    @Test
    public void test03LasPreguntasSalenEnOrden(){
        Pregunta[] preguntas = {new Pregunta(""),new Pregunta(""),new Pregunta(""),new Pregunta("")};

        Encuesta encuesta_1 = new Encuesta(preguntas);

        for (Pregunta pregunta : preguntas){
            Assertions.assertTrue(pregunta == encuesta_1.hacerPregunta());
        }
    }

    @Test
    public void test04NoSePuedePreguntarSiYaSeHizoLaUltimaPreunta(){
        Pregunta[] preguntas = {new Pregunta("")};

        Encuesta encuesta_1 = new Encuesta(preguntas);

        encuesta_1.hacerPregunta();

        Assertions.assertThrows(RuntimeException.class,()->{
            encuesta_1.hacerPregunta();
        });
    }

    @Test
    public void test05EncuestaDevuelvelasRespuestasVaciasSiNoSeRespondio(){
        Pregunta[] preguntas = {new Pregunta("")};

        Encuesta encuesta_1 = new Encuesta(preguntas);
        ArrayList<String> respuestas = encuesta_1.respuestas();
        Assertions.assertTrue(respuestas.isEmpty());

    }

    @Test
    public void test06EncustaDevuelveLaRespuesta(){
        Pregunta[] preguntas = {new Pregunta("")};

        Encuesta encuesta_1 = new Encuesta(preguntas);

        Pregunta pregunta_1 = encuesta_1.hacerPregunta();

        pregunta_1.responder("hola");

        ArrayList<String> respuestas = encuesta_1.respuestas();

        Assertions.assertEquals( new ArrayList<>(List.of("hola")),respuestas);
    }

    @Test
    public void test07EncuestaDevuelveLatodasRespuestas(){
        Pregunta[] preguntas ={new Pregunta(""),
                              new PreguntaRespuestasCerradas("",new String[]{"si","no"}),
                              new PreguntaSemiCerradaSemiAbierta("",new String[]{"inicial","primario","secundario"}),
                              new PreguntaRespuestaMultiple("",new String[]{"Lunes","Martes","Miercoles","Jueves","Viernes"})
        };

        Encuesta encuesta_1 = new Encuesta(preguntas);
        encuesta_1.hacerPregunta().responder("Hola");
        encuesta_1.hacerPregunta().responder("no");
        encuesta_1.hacerPregunta().responder("terciaro");
        Pregunta pregunta = encuesta_1.hacerPregunta();
        pregunta.responder("Viernes");
        pregunta.responder("Sabado");

        Assertions.assertEquals(new ArrayList<>(List.of("Hola","no","terciaro","Viernes","Sabado")), encuesta_1.respuestas());

        }

        @Test
        void test08SerializarEnUnJSON(){
        Encuesta encuesta = new Encuesta(new Pregunta[]{
                new Pregunta("¿Como estas?"),
                new Pregunta("¿Numero de DNI?")
        });

        ArrayList<DatosPregunta> preguntas_stream = encuesta.preguntasListadas();

        ObjectMapper mapper = new ObjectMapper();
        try{
            String js = mapper.writeValueAsString(preguntas_stream);
            Assertions.assertFalse(js.isEmpty());
        }
        catch (Exception error){
            throw new RuntimeException("Fallo al escribir");
        }

     }

     @Test
    void test09SerializarEncuestaTerminadaJSON(){
         Encuesta encuesta = new Encuesta(new Pregunta[]{
                 new Pregunta("¿Como estas?"),
                 new Pregunta("¿Numero de DNI?")
         });
         encuesta.hacerPregunta().responder("Bien");
         encuesta.hacerPregunta().responder("2");

         var js = encuesta.toJSON();

         Assertions.assertTrue(js.contains("¿Como estas?"));
         Assertions.assertTrue(js.contains("¿Numero de DNI?"));
         Assertions.assertTrue(js.contains("Bien"));
         Assertions.assertTrue(js.contains("2"));
     }
    @Test
    void  test10GuardarEncusta() throws IOException {
        Encuesta encuesta = new Encuesta(new Pregunta[]{
                new Pregunta("¿Como estas?"),
                new Pregunta("¿Numero de DNI?")
        });
        encuesta.hacerPregunta().responder("Bien");
        encuesta.hacerPregunta().responder("2");

        Assertions.assertDoesNotThrow(()-> {encuesta.save("/home/maxinux/encuestaEJ.json");});
    }
    @Test
    void  test11GuardarEncustaCSV() throws IOException {
        Encuesta encuesta = new Encuesta(new Pregunta[]{
                new Pregunta("¿Como estas?"),
                new Pregunta("¿Numero de DNI?")
        });
        encuesta.hacerPregunta().responder("Bien");
        encuesta.hacerPregunta().responder("2");

        Assertions.assertDoesNotThrow(()-> {encuesta.save("/home/maxinux/encuestaEJ.csv");});
    }

}


