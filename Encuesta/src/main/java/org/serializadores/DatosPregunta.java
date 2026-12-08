package org.serializadores;

import org.modelo.Pregunta;

public class DatosPregunta {
    public String enunciadoDeUnaPregunta;
    public String tipoDePregunta ;
    public String[] respuestasCerradas;

    public DatosPregunta(Pregunta unaPregunta){
        unaPregunta.iniciarDatos(this);
    }
}
