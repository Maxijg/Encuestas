package org.modelo;

import java.util.List;
import java.util.UUID;

/**
 * Lo que manda quien responde para una pregunta: los códigos de las opciones elegidas
 * y/o un texto (respuesta abierta o el "¿Cuál?" de una opción que abre texto).
 */
public record ValorRespuesta(UUID preguntaId, List<Integer> opciones, String texto) {

    public List<Integer> opcionesONada() {
        return opciones == null ? List.of() : opciones;
    }

    public String textoLimpio() {
        return texto == null ? "" : texto.strip();
    }
}
