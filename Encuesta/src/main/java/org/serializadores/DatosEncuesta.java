package org.serializadores;

import org.modelo.Encuesta;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Vista completa de una encuesta para el admin. */
public record DatosEncuesta(UUID id, String slug, String titulo, String descripcion, EstadoEncuesta estado,
                            FormatoExport formatoExport, Instant creadaEn, Instant publicadaEn,
                            long cantidadEnvios, List<DatosPregunta> preguntas) {

    public static DatosEncuesta desde(Encuesta encuesta, long cantidadEnvios) {
        return new DatosEncuesta(encuesta.id(), encuesta.slug(), encuesta.titulo(), encuesta.descripcion(),
                encuesta.estado(), encuesta.formatoExport(), encuesta.creadaEn(), encuesta.publicadaEn(),
                cantidadEnvios, encuesta.preguntas().stream().map(DatosPregunta::desde).toList());
    }
}
