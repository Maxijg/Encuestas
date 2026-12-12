package org.serializadores;

import org.modelo.FabricaDePreguntas;
import org.modelo.Opcion;
import org.modelo.Pregunta;
import org.modelo.reglas.ReglasPregunta;

import java.util.List;
import java.util.UUID;

/**
 * Una pregunta tal como viaja por la API (de ida al front y de vuelta desde el editor).
 * tipo: "Abierta" | "Cerrada" | "Semi-Cerrada" | "Multiple" | "Semi-Multiple".
 */
public record DatosPregunta(UUID id, String codigo, String tipo, String enunciado, Boolean obligatoria,
                            List<Opcion> opciones, ReglasPregunta reglas) {

    public static DatosPregunta desde(Pregunta pregunta) {
        return new DatosPregunta(pregunta.id(), pregunta.codigo(), pregunta.tipo(), pregunta.enunciado(),
                pregunta.obligatoria(), pregunta.opciones(), pregunta.reglas());
    }

    /**
     * Crea la Pregunta del modelo. Si no trae id se genera uno; si no trae código se usa P&lt;posición&gt;.
     * Las preguntas son obligatorias salvo que se diga lo contrario.
     */
    public Pregunta aPregunta(int posicion) {
        String codigoFinal = codigo == null || codigo.isBlank() ? "P" + posicion : codigo.strip();
        return FabricaDePreguntas.crear(tipo, id == null ? UUID.randomUUID() : id, codigoFinal,
                enunciado == null ? null : enunciado.strip(),
                obligatoria == null || obligatoria,
                opciones == null ? List.of() : opciones,
                reglas);
    }
}
