package org.persistencia;

import org.jdbi.v3.core.Jdbi;
import org.modelo.Envio;
import org.modelo.Respuesta;

import java.math.BigDecimal;
import java.sql.Array;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Lee envíos para el CSV. Usa un cursor (fetch size dentro de una transacción) para no
 * traer todas las filas a memoria cuando una encuesta tiene muchas respuestas.
 */
public class LectorDeEnviosPostgres implements LectorDeEnvios {

    private static final int TAMANIO_LOTE = 500;

    private final Jdbi jdbi;

    public LectorDeEnviosPostgres(Jdbi jdbi) {
        this.jdbi = jdbi;
    }

    @Override
    public void recorrer(UUID encuestaId, Consumer<Envio> consumidor) {
        jdbi.useTransaction(handle -> {
            AgrupadorDeFilas agrupador = new AgrupadorDeFilas(encuestaId, consumidor);
            handle.createQuery("""
                            SELECT e.id AS envio_id, e.enviado_en, e.idempotency_key,
                                   r.pregunta_id, r.opciones_elegidas, r.texto, r.numero
                            FROM envios e
                            LEFT JOIN respuestas r ON r.envio_id = e.id
                            WHERE e.encuesta_id = :encuestaId
                            ORDER BY e.enviado_en, e.id
                            """)
                    .bind("encuestaId", encuestaId)
                    .setFetchSize(TAMANIO_LOTE)
                    .map((rs, ctx) -> {
                        UUID preguntaId = rs.getObject("pregunta_id", UUID.class);
                        Respuesta respuesta = null;
                        if (preguntaId != null) {
                            respuesta = new Respuesta(preguntaId, enteros(rs.getArray("opciones_elegidas")),
                                    rs.getString("texto"), rs.getBigDecimal("numero"));
                        }
                        return new Fila(rs.getObject("envio_id", UUID.class),
                                rs.getObject("idempotency_key", UUID.class),
                                RepositorioEncuestasPostgres.instante(rs, "enviado_en"),
                                respuesta);
                    })
                    .forEach(agrupador::agregar);
            agrupador.terminar();
        });
    }

    @Override
    public Map<UUID, Long> contarPorEncuesta() {
        Map<UUID, Long> conteos = new HashMap<>();
        jdbi.useHandle(handle -> handle.createQuery("SELECT encuesta_id, COUNT(*) AS cantidad FROM envios GROUP BY encuesta_id")
                .map((rs, ctx) -> Map.entry(rs.getObject("encuesta_id", UUID.class), rs.getLong("cantidad")))
                .forEach(par -> conteos.put(par.getKey(), par.getValue())));
        return conteos;
    }

    private static List<Integer> enteros(Array array) throws java.sql.SQLException {
        if (array == null) {
            return List.of();
        }
        return Arrays.asList((Integer[]) array.getArray());
    }

    private record Fila(UUID envioId, UUID idempotencyKey, Instant enviadoEn, Respuesta respuesta) {
    }

    /** Junta las filas consecutivas del mismo envío (vienen ordenadas) en un Envio. */
    private static final class AgrupadorDeFilas {
        private final UUID encuestaId;
        private final Consumer<Envio> consumidor;
        private Fila actual;
        private List<Respuesta> respuestas = new ArrayList<>();

        AgrupadorDeFilas(UUID encuestaId, Consumer<Envio> consumidor) {
            this.encuestaId = encuestaId;
            this.consumidor = consumidor;
        }

        void agregar(Fila fila) {
            if (actual != null && !actual.envioId().equals(fila.envioId())) {
                terminar();
            }
            if (actual == null) {
                actual = fila;
            }
            if (fila.respuesta() != null) {
                respuestas.add(fila.respuesta());
            }
        }

        void terminar() {
            if (actual != null) {
                consumidor.accept(new Envio(actual.envioId(), encuestaId, actual.idempotencyKey(),
                        actual.enviadoEn(), List.copyOf(respuestas)));
            }
            actual = null;
            respuestas = new ArrayList<>();
        }
    }
}
