package org.serializadores;

import org.modelo.Encuesta;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;

import java.time.Instant;
import java.util.UUID;

/** Una fila del listado de encuestas del admin. */
public record ResumenEncuesta(UUID id, String slug, String titulo, EstadoEncuesta estado, FormatoExport formatoExport,
                              Instant creadaEn, Instant publicadaEn, int cantidadPreguntas, long cantidadEnvios) {

    public static ResumenEncuesta desde(Encuesta encuesta, long cantidadEnvios) {
        return new ResumenEncuesta(encuesta.id(), encuesta.slug(), encuesta.titulo(), encuesta.estado(),
                encuesta.formatoExport(), encuesta.creadaEn(), encuesta.publicadaEn(),
                encuesta.preguntas().size(), cantidadEnvios);
    }
}
