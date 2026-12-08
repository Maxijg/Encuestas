package org.modelo;

import org.eclipse.jetty.websocket.server.internal.DelegatedServerUpgradeRequest;
import org.serializadores.DatosPregunta;

public class PreguntaSemiCerradaSemiAbierta extends PreguntaRespuestasCerradas{


    public PreguntaSemiCerradaSemiAbierta(String unEnunciado, String[] respuestasCerradas){
        super(unEnunciado, respuestasCerradas);
    }

    @Override
    public void responder(String unaRespuesta) {
        setRespuestaSemiCerradSemiAbierta(unaRespuesta);
        seRespondio();
    }

    @Override
    public void iniciarDatos(DatosPregunta datos){
        super.iniciarDatos(datos);
        datos.tipoDePregunta = "Semi-Cerrada";
    }

    public void setRespuestaSemiCerradSemiAbierta(String unaRespuesta){
        if (super.estaEntreLasOpciones(unaRespuesta)){
            setRespuesta(unaRespuesta);

        }
        else{
            respuesta = new Respuesta(unaRespuesta);
        }
    }
}
