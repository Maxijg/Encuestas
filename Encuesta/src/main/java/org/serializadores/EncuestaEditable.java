package org.serializadores;

import org.modelo.FormatoExport;

import java.util.List;

/** Cuerpo de crear/editar una encuesta desde el editor del admin. */
public record EncuestaEditable(String titulo, String descripcion, FormatoExport formatoExport,
                               List<DatosPregunta> preguntas) {
}
