package org.modelo;

import org.serializadores.DatosPregunta;

import java.util.Arrays;

public class PreguntaRespuestasCerradas extends Pregunta{

    private final int _cantidadDeRespuestas ;
    private String[] opciones = {};

    public PreguntaRespuestasCerradas( String unEnuciado ,String[] resouestasCerradas) {
        super(unEnuciado);
        _cantidadDeRespuestas = resouestasCerradas.length;
        opciones = resouestasCerradas;
    }

    public PreguntaRespuestasCerradas(PreguntaRespuestasCerradas otraPregunta){
        super(otraPregunta);
        opciones = otraPregunta.opciones;
        _cantidadDeRespuestas = opciones.length;
    }


    public int getCantidadDeRespuestas(){
        return _cantidadDeRespuestas;
    }

    public String indexOpciones(int index){
        return opciones[index];
    }

    @Override
    public void responder(String unaRespuesta) {

        if (! estaEntreLasOpciones(unaRespuesta)){
            throw new IllegalArgumentException(unaRespuesta + " no esta en "+ opciones);
        }

         setRespuesta(unaRespuesta);

        seRespondio();

    }

    @Override
    public void setRespuesta(Object unaRespuesta){
        super.setRespuesta(numeroDeOpciones(unaRespuesta));
    }

    public int numeroDeOpciones(Object unaRespuesta) {
        return Arrays.asList(opciones).indexOf(unaRespuesta) + 1;
    }


    @Override
    public PreguntaRespuestasCerradas copiar(){
        return new PreguntaRespuestasCerradas(this);
    }
    @Override
    public void iniciarDatos(DatosPregunta datos){
        super.iniciarDatos(datos);
        datos.tipoDePregunta = "Cerrada";
        datos.respuestasCerradas = opciones;
    }

    protected boolean estaEntreLasOpciones(String unaRespuesta) {
        return Arrays.asList(opciones).contains(unaRespuesta);
    }
}
