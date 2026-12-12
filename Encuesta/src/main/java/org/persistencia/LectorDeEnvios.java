package org.persistencia;

import org.modelo.Envio;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Lectura de envíos para exportar y contar. */
public interface LectorDeEnvios {

    /** Recorre los envíos de una encuesta en orden de llegada, sin cargarlos todos en memoria. */
    void recorrer(UUID encuestaId, Consumer<Envio> consumidor);

    /** Cantidad de envíos por encuesta (las que no tienen envíos no aparecen). */
    Map<UUID, Long> contarPorEncuesta();
}
