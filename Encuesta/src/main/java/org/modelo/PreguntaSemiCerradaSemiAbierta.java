package org.modelo;

import org.modelo.reglas.ReglasPregunta;

import java.util.List;
import java.util.UUID;

/** Una sola opción; alguna opción (p.ej. "Otro") puede pedir un "¿Cuál?". */
public class PreguntaSemiCerradaSemiAbierta extends PreguntaRespuestasCerradas {

    public static final String TIPO = "Semi-Cerrada";

    public PreguntaSemiCerradaSemiAbierta(UUID id, String codigo, String enunciado, boolean obligatoria,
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
    public PreguntaSemiCerradaSemiAbierta copiar(UUID nuevoId) {
        return new PreguntaSemiCerradaSemiAbierta(nuevoId, codigo, enunciado, obligatoria, opciones, reglas);
    }
}
