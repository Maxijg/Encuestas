package org.persistencia;

import org.modelo.Encuesta;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioEncuestas {

    /**
     * Crea o actualiza la encuesta. Las preguntas se reemplazan solo si está en BORRADOR
     * (una encuesta publicada tiene el esquema congelado).
     */
    void guardar(Encuesta encuesta);

    Optional<Encuesta> buscarPorId(UUID id);

    Optional<Encuesta> buscarPorSlug(String slug);

    /** Todas las encuestas, las más nuevas primero. */
    List<Encuesta> listar();
}
