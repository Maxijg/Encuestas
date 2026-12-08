package org.modelo;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jetbrains.annotations.NotNull;
import org.serializadores.DatosPregunta;

public class Encuesta extends ClassEncuesta{
    private Pregunta[] preguntas;
    private int indice = -1;

    public Encuesta(Pregunta[] preguntas_iniciales){
        preguntas = preguntas_iniciales;
    }

    public Encuesta(Encuesta otro){
        this.preguntas = otro.copiaDePreguntas();
        indice = -1;
    }

    public Pregunta hacerPregunta(){
        indice++;
        return preguntas[indice];

    };

    public ArrayList<String> respuestas(){
        ArrayList<String> respuestas = new ArrayList<String>();

        for (Pregunta preguntaACargar:preguntas){
            preguntaACargar.cargarRespuesta(respuestas);
        }

        return respuestas;
    }

    public ArrayList<DatosPregunta> preguntasListadas(){
        ArrayList<DatosPregunta> enunciados = new ArrayList<DatosPregunta>();
        for(Pregunta pregunta:preguntas){
            pregunta.cargarDatos(enunciados);
        }
        return enunciados;
    }
    public Pregunta[] copiaDePreguntas(){
        Pregunta[] copia = new Pregunta[preguntas.length];
        for (int i = 0; i < preguntas.length; i++) {
            copia[i] = preguntas[i].copiar(); // constructor de copia
        }

        return copia;
    }
    public String toJSON(){
        ObjectMapper mapper = new ObjectMapper();
        String encuesta_json = new String();
        ArrayList<String[]> preguntas_respondidas = paresEnunciadoRespuesta();
        try {
            encuesta_json = mapper.writeValueAsString(preguntas_respondidas);
        }
        catch (JsonProcessingException e){
            throw new RuntimeException("fallo encuesta al converitr a strin con el mensaje " + e);
        }
        return encuesta_json;
    }

    @NotNull
    public ArrayList<String[]> paresEnunciadoRespuesta() {
        ArrayList<String[]> preguntas_respondidas = new ArrayList<String[]>();

        for(Pregunta pregunta_respondida : preguntas){
            pregunta_respondida.agregarRespondida(preguntas_respondidas);
        }
        return preguntas_respondidas;
    }

    public void save(String path){
        try {
        Files.writeString(Path.of(path),this.toJSON());
        } catch (java.io.IOException e){
            throw new RuntimeException("fallo al crear el archivo");
        }
    }

}
