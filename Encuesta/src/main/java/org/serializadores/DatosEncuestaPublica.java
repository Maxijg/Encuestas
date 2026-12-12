package org.serializadores;

import org.modelo.Encuesta;

import java.util.List;

/** Lo que ve quien responde: sin estado, fechas ni autor. */
public record DatosEncuestaPublica(String slug, String titulo, String descripcion, List<DatosPregunta> preguntas) {

    public static DatosEncuestaPublica desde(Encuesta encuesta) {
        return new DatosEncuestaPublica(encuesta.slug(), encuesta.titulo(), encuesta.descripcion(),
                encuesta.preguntas().stream().map(DatosPregunta::desde).toList());
    }
}
