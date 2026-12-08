package org.modelo;

public abstract class ClassPregunta {
    public abstract void responder(String respuesta);

    public void nosePuedeRespondermasDeUnaVez(){
        throw new RuntimeException("No se puede responder mas de una vez");
    }
}

