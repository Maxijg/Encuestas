package org.modelo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** El formulario completo que manda una persona: una respuesta por pregunta. */
public record Envio(UUID id, UUID encuestaId, UUID idempotencyKey, Instant enviadoEn, List<Respuesta> respuestas) {
}
