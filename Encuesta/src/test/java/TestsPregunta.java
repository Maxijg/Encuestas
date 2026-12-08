
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.*;


public class TestsPregunta {
    @Test
    public void test01PreguntaRespuestaLibre() throws Exception{

        Pregunta pregunta_1 = new Pregunta("");
        Assertions.assertDoesNotThrow(() -> {
            pregunta_1.responder("");
        });

    }
    @Test
    public void test02PreguntaRespuestaCerrada() throws Exception{
        String[] opciones = {"m","f","x"};
        Pregunta pregunta_1 = new PreguntaRespuestasCerradas("",opciones);

        Assertions.assertDoesNotThrow(() -> {
            pregunta_1.responder("m");
        });

    }

    @Test
    public void test03PreguntaRespuestaCerradaFallaRespuestaNoContemplada(){
        String[] opciones = {"m","f","x"};
        Pregunta pregunta_1 = new PreguntaRespuestasCerradas("",opciones);
        Assertions.assertThrows(IllegalArgumentException.class,() -> {
            pregunta_1.responder("asadada");
        });
    }



    @Test
    public void test05PreguntaSemiCerradaSemeAbiertaPermiteRespuestaAbierta(){
        String[] opciones = {"m","f","x"};
        Pregunta pregunta_1 = new PreguntaSemiCerradaSemiAbierta("",opciones);
        try{
            pregunta_1.responder("");
            Assertions.assertTrue(true);
        }
        catch (Throwable error){
            Assertions.assertFalse(true);
        };
    }

    @Test
    public void test06PreguntaSemiCerradSemirAbiertaPermiteRespuestaCerrada(){
        String[] opciones = {"m","f","x"};
        Pregunta pregunta_1 = new PreguntaSemiCerradaSemiAbierta("",opciones);
        Assertions.assertDoesNotThrow(() -> {
            pregunta_1.responder("m");
        });
    }


    @Test
    public void test08PreguntasNoPermitenContestarMasDeUnaVez(){
        String[] opciones = {"m","f","x"};
        Pregunta pregunta_0 = new Pregunta("");
        Pregunta pregunta_1 = new PreguntaRespuestasCerradas("",opciones);
        Pregunta pregunta_2 = new PreguntaSemiCerradaSemiAbierta("",opciones);

        pregunta_0.responder("");
        pregunta_1.responder("m");
        pregunta_2.responder("x");

        Assertions.assertThrows( RuntimeException.class,() -> {
            pregunta_0.responder("fsafasfa");
        });

        Assertions.assertThrows(RuntimeException.class,() -> {
            pregunta_1.responder("f");
        });

        Assertions.assertThrows(RuntimeException.class,() -> {
            pregunta_2.responder("m");
        });

    }
    @Test
    public void test09PreguntaMultiplePermiteMultipleRespuestas(){
        String[] opciones = {"m","f","x"};
        Pregunta pregunta_0 = new PreguntaRespuestaMultiple("",opciones);
        Assertions.assertDoesNotThrow(() -> {
                pregunta_0.responder("");
                pregunta_0.responder("m");
                pregunta_0.responder("x");
                pregunta_0.responder("");
                pregunta_0.responder("m");
                pregunta_0.responder("x");
        });

    }

    @Test
    public void test10PreguntaDevuelveRespuestaVacia(){
        Pregunta pregunta = new Pregunta("");

        Assertions.assertEquals("",pregunta.respuesta().getValor());
    }

    @Test
    public void test11PreguntaDevuelveRespuestaDePreguntaAbierta(){
        Pregunta pregunta = new Pregunta("");
        pregunta.responder("hola");
        Assertions.assertEquals("hola",pregunta.respuesta().getValor());
    }

    @Test
    public void test12PreguntaDevulveRespuestaDePreguntaCerrada(){
        String[] opciones = {"si","no"};
        Pregunta pregunta = new PreguntaRespuestasCerradas("",opciones);

        pregunta.responder("si");
        Assertions.assertEquals("si",pregunta.respuesta().getValor());
    }

    @Test
    public void test13PreguntaDuelveRespuestaSemiCerradSemiAbiertaParteAbierta(){
        String[] opciones = {"si","no","quiza"};
        Pregunta pregunta = new PreguntaSemiCerradaSemiAbierta("",opciones);

        pregunta.responder("No se");

        Assertions.assertEquals("No se",pregunta.respuesta().getValor());
    }

    @Test
    public void test14PreguntaDuelveRespuestaSemiCerradSemiAbiertaParteCerrada(){
        String[] opciones = {"si","no","quiza"};
        Pregunta pregunta = new PreguntaSemiCerradaSemiAbierta("",opciones);

        pregunta.responder("no");

        Assertions.assertEquals("no",pregunta.respuesta().getValor());
    }

    @Test
    public void test15PreguntaDevuelveTodasLasRespuestasDePreguntaMultiple(){
        PreguntaRespuestaMultiple pregunta_1 = new PreguntaRespuestaMultiple("",new String[]{"a","b","c"});

        pregunta_1.responder("a");
        pregunta_1.responder("b");
        pregunta_1.responder("c");
        pregunta_1.responder("d");
        RespuestaMultiple res = pregunta_1.respuesta();

        Assertions.assertTrue(res.getValor().contains("a"));
        Assertions.assertTrue(res.getValor().contains("b"));
        Assertions.assertTrue(res.getValor().contains("c"));
        Assertions.assertTrue(res.getValor().contains("d"));
    }


}
