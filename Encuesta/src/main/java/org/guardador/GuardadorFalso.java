package org.guardador;

import org.modelo.Respuesta;

import java.util.ArrayList;
import java.util.List;

public class GuardadorFalso implements GuardadorDeRespuestas{
   public  List<List<Respuesta>> recibidas = new ArrayList<>();

    @Override
    public void guardar(List<Respuesta> respuestas) {
        recibidas.add(respuestas);
    }
}
