package org.servidor;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;

import org.modelo.Encuesta;
import org.modelo.Pregunta;


import org.serializadores.CreadorDeCSV;
import org.serializadores.RecibidorRespuesta;

import java.util.ArrayList;

import java.util.Stack;

public class EncuestaServer {
    private Encuesta encuestaAComunicarse;
    public EncuestaServer(Encuesta unaEncuesta){
        encuestaAComunicarse = unaEncuesta;
    }
    private Stack<Encuesta> encuestasActivas = new Stack<Encuesta>();


    public Javalin create(){
        String frontend = System.getenv("FRONTEND_URL");

        Javalin appServer = Javalin.create(configuracion ->{
            configuracion.bundledPlugins.enableCors(cors ->
                    cors.addRule(it ->{
                        if (frontend != null) it.allowHost(frontend);
                        else it.anyHost();
                    })
            );
        });


        appServer.get("api/preguntas", this::responderPedidoDePreguntas);
        appServer.get("/api/respuestas",this::responderPedidoDeRespuestas);
        appServer.post("api/responder",this::responderUnaPreguntaActual);
        return appServer;
    }

    public void start(Javalin unaApp,int un_puerto) {
        unaApp.start(un_puerto);
    }

    private void responderPedidoDePreguntas(io.javalin.http.Context contexto) {
        Encuesta nuevaCopiaEncuesta = new Encuesta(encuestaAComunicarse);
        encuestasActivas.push(nuevaCopiaEncuesta);
        contexto.json(nuevaCopiaEncuesta.preguntasListadas());
    }

    private void responderPedidoDeRespuestas(io.javalin.http.Context contexto) {
        contexto.json(encuestaAComunicarse.respuestas());
    }

    private void responderUnaPreguntaActual( io.javalin.http.Context contexto) {
        ObjectMapper mapper = new ObjectMapper();
        ArrayList<RecibidorRespuesta> respuestas_recibidas =new ArrayList<RecibidorRespuesta>(){};

        try{
            var contenido = contexto.body();
            respuestas_recibidas = mapper.readValue(contexto.body(), new TypeReference<ArrayList<RecibidorRespuesta>>(){});
        }
        catch (Exception error){

        };
        Encuesta encuestaAResponder =  encuestasActivas.pop();
        for(RecibidorRespuesta respuesta_recibida: respuestas_recibidas){
            Pregunta preguntaActual = encuestaAResponder.hacerPregunta();
            preguntaActual.responder(respuesta_recibida.respuesta);
        };
        CreadorDeCSV.crearPara(encuestaAResponder,String.format("/home/maxinux/Proyecto_encuestas/QuesTionariosRespondidos/%d.csv",encuestasActivas.size()));
        contexto.status(201);
    }


}

