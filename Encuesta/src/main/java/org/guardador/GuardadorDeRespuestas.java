package org.guardador;

import org.modelo.Envio;

/**
 * Donde se guardan los envíos de las encuestas.
 * Debe ser idempotente: si llega dos veces un envío con la misma idempotencyKey, se guarda una sola vez.
 */
public interface GuardadorDeRespuestas {
    void guardar(Envio envio);
}
