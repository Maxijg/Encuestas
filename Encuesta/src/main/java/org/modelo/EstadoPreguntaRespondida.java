package org.modelo;

public class EstadoPreguntaRespondida extends EstadoPregunta{
    public EstadoPreguntaRespondida(Pregunta pregunta) {
        super(pregunta);
    }

    @Override
    public  EstadoPregunta responder(){
        this.preguntaEnEstado.nosePuedeRespondermasDeUnaVez();
        return this;
    }
}
