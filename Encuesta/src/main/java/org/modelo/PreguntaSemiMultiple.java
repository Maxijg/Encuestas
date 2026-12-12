package org.modelo;

import org.modelo.reglas.ReglasPregunta;

import java.util.List;
import java.util.UUID;

/** Varias opciones, y alguna (p.ej. "Otra") puede pedir un "¿Cuál?". */
public class PreguntaSemiMultiple extends PreguntaRespuestaMultiple {

    public static final String TIPO = "Semi-Multiple";

    public PreguntaSemiMultiple(UUID id, String codigo, String enunciado, boolean obligatoria,
                                List<Opcion> opciones, ReglasPregunta reglas) {
        super(id, codigo, enunciado, obligatoria, opciones, reglas);
    }

    @Override
    public String tipo() {
        return TIPO;
    }

    @Override
    protected boolean permiteTextoLibre() {
        return true;
    }

    @Override
    public PreguntaSemiMultiple copiar(UUID nuevoId) {
        return new PreguntaSemiMultiple(nuevoId, codigo, enunciado, obligatoria, opciones, reglas);
    }
}
