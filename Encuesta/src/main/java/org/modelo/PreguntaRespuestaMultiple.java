package org.modelo;

import org.serializadores.DatosPregunta;

import java.util.ArrayList;

public class PreguntaRespuestaMultiple extends PreguntaRespuestasCerradas {

    private RespuestaMultiple respuesta = new RespuestaMultiple();

    public PreguntaRespuestaMultiple(String unEnunciado, String[] respuestasCerradas){
        super(unEnunciado, respuestasCerradas);
    }

    public PreguntaRespuestaMultiple(PreguntaRespuestaMultiple otraPregunta){
        super(otraPregunta);
        respuesta = new RespuestaMultiple();
    }

    @Override
    public PreguntaRespuestaMultiple copiar(){
        return new PreguntaRespuestaMultiple(this);
    }

    @Override
    public void setRespuesta(Object unaRespuesta){
        respuesta.add(unaRespuesta);
    }

    @Override
    public RespuestaMultiple respuesta(){
        return respuesta;
    }

    @Override
    public void responder(String unaRespuesta) {
        if (estaEntreLasOpciones(unaRespuesta)){
            setRespuesta(numeroDeOpciones(unaRespuesta));
        }
        else {
            setRespuesta(unaRespuesta);
        }

    }

    @Override
    public void cargarRespuesta(ArrayList<String> unaListaDeRespuesta){
        respuesta.guardarEnLista(unaListaDeRespuesta);
    }

    public void iniciarDatos(DatosPregunta datos){
        super.iniciarDatos(datos);
        datos.tipoDePregunta = "Multiple";
    }

    @Override
    public String valorDeRepuesta() {
        var valores = respuesta.getValor();
        String stringValor = "";
        for(Object valor : valores){
            stringValor = stringValor + valor.toString() + ",";
        }

        return stringValor;
    }
}
