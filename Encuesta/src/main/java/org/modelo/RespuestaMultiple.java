package org.modelo;

import java.util.ArrayList;

public class RespuestaMultiple extends Respuesta{
    private ArrayList<Object> valores = new ArrayList<>();

    public RespuestaMultiple(){
        super("");
    };

    public void add(Object unaRespuesta){
        valores.add(unaRespuesta);
    }

    @Override
    public ArrayList<Object> getValor(){
        return valores;
    }

    @Override
    public void guardarEnLista(ArrayList<String> unaLista){
        for (Object respuesta: valores){
            unaLista.add(respuesta.toString());
        }
    }


}
