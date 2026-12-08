package org.modelo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.serializadores.DatosPregunta;

import java.util.ArrayList;

public class Pregunta extends ClassPregunta {

    private EstadoPregunta estado = new EstadoPreguntaSinResponder(this);
    public Respuesta respuesta = new RespuestaVacia();
    private String enunciado ;

    public Pregunta(String unEnunciado){
        enunciado = unEnunciado;
    }

    public Pregunta(Pregunta otraPregunta){
        enunciado = otraPregunta.enunciado;
        EstadoPregunta estado = new EstadoPreguntaSinResponder(this);
        Respuesta respuesta = new RespuestaVacia();
    }

    @Override
    public String toString(){
        return enunciado;
    }

    public Pregunta copiar(){
        return new Pregunta(this);
    }

    public String getEnunciado(){return enunciado;}

    public void setRespuesta(Object unaRespuesta){
        respuesta = new Respuesta(unaRespuesta);
    }

    public void responder(String unaRespuesta){
        setRespuesta(unaRespuesta);
        seRespondio();
    }

    public Respuesta respuesta(){
        return respuesta;
    }

    public void seRespondio(){
        estado = estado.responder();
    }

    public void cargarRespuesta(ArrayList<String> unaListaDeRespuesta){
        respuesta.guardarEnLista(unaListaDeRespuesta);
    }

    public void iniciarDatos(DatosPregunta datos){
        datos.enunciadoDeUnaPregunta =enunciado;
        datos.tipoDePregunta = "Abierta";

    }

    public void cargarDatos(ArrayList<DatosPregunta> unaLista){
        DatosPregunta datos = new DatosPregunta(this);
        unaLista.add(datos);
    }

    public void agregarRespondida(ArrayList<String[]> lista_de_preguntas){
        String[] pregunta_y_respuesta = new String[]{enunciado, valorDeRepuesta()};
        lista_de_preguntas.add(pregunta_y_respuesta);
    }

    public String valorDeRepuesta() {
        return respuesta.getValor().toString().strip();
    }
}
