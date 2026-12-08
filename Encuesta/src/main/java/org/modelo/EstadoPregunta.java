package org.modelo;

public class EstadoPregunta {
    Pregunta preguntaEnEstado ;
    public EstadoPregunta(Pregunta pregunta){
        preguntaEnEstado = pregunta;
    };

    public EstadoPregunta responder(){
        return this;
    };
}
