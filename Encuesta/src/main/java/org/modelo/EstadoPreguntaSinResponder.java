package org.modelo;

public class EstadoPreguntaSinResponder extends EstadoPregunta{
    public EstadoPreguntaSinResponder(Pregunta pregunta) {
        super(pregunta);
    }

    @Override
    public EstadoPregunta responder(){
        return new EstadoPreguntaRespondida(preguntaEnEstado);
    }
}
