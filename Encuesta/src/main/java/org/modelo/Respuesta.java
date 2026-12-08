package org.modelo;

import java.util.ArrayList;

public class Respuesta {
    private Object valor;

    public  Respuesta(Object unaRespuesta){
        valor = unaRespuesta;
    };

    public  Object getValor(){
        return valor;
    }

    public void guardarEnLista(ArrayList<String> unaLista){
        unaLista.add(valor.toString());
    }
}
