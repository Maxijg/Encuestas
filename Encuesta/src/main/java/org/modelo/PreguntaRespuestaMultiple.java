package org.modelo;

import org.modelo.reglas.ReglasPregunta;

import java.util.List;
import java.util.UUID;

/** Se pueden elegir varias opciones (con mínimo/máximo opcional). */
public class PreguntaRespuestaMultiple extends PreguntaRespuestasCerradas {

    public static final String TIPO = "Multiple";

    public PreguntaRespuestaMultiple(UUID id, String codigo, String enunciado, boolean obligatoria,
                                     List<Opcion> opciones, ReglasPregunta reglas) {
        super(id, codigo, enunciado, obligatoria, opciones, reglas);
    }

    @Override
    public String tipo() {
        return TIPO;
    }

    @Override
    protected boolean permiteVarias() {
        return true;
    }

    @Override
    public PreguntaRespuestaMultiple copiar(UUID nuevoId) {
        return new PreguntaRespuestaMultiple(nuevoId, codigo, enunciado, obligatoria, opciones, reglas);
    }
}
