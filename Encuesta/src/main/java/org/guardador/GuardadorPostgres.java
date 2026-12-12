package org.guardador;

import org.jdbi.v3.core.Jdbi;
import org.modelo.Envio;
import org.modelo.Respuesta;

/**
 * Guarda cada envío y sus respuestas en una sola transacción: o se guarda todo o nada.
 * La idempotencia la da la restricción UNIQUE sobre envios.idempotency_key: si el mismo
 * formulario llega dos veces (doble click, reintento), el segundo INSERT no hace nada.
 */
public class GuardadorPostgres implements GuardadorDeRespuestas {

    private final Jdbi jdbi;

    public GuardadorPostgres(Jdbi jdbi) {
        this.jdbi = jdbi;
    }

    @Override
    public void guardar(Envio envio) {
        jdbi.useTransaction(handle -> {
            int insertados = handle.createUpdate("""
                            INSERT INTO envios (id, encuesta_id, enviado_en, idempotency_key)
                            VALUES (:id, :encuestaId, :enviadoEn, :clave)
                            ON CONFLICT (idempotency_key) DO NOTHING
                            """)
                    .bind("id", envio.id())
                    .bind("encuestaId", envio.encuestaId())
                    .bind("enviadoEn", java.sql.Timestamp.from(envio.enviadoEn()))
                    .bind("clave", envio.idempotencyKey())
                    .execute();
            if (insertados == 0) {
                return; // ya estaba guardado
            }
            for (Respuesta respuesta : envio.respuestas()) {
                handle.createUpdate("""
                                INSERT INTO respuestas (envio_id, pregunta_id, opciones_elegidas, texto, numero)
                                VALUES (:envioId, :preguntaId, :opciones, :texto, :numero)
                                """)
                        .bind("envioId", envio.id())
                        .bind("preguntaId", respuesta.preguntaId())
                        .bindArray("opciones", Integer.class, respuesta.opciones())
                        .bind("texto", respuesta.texto())
                        .bind("numero", respuesta.numero())
                        .execute();
            }
        });
    }
}
