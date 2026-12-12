package org.guardador;

import org.modelo.Envio;
import org.persistencia.LectorDeEnvios;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Guardador en memoria para tests: no necesita base de datos. */
public class GuardadorFalso implements GuardadorDeRespuestas, LectorDeEnvios {
    public final List<Envio> recibidos = Collections.synchronizedList(new ArrayList<>());

    @Override
    public synchronized void guardar(Envio envio) {
        boolean repetido = recibidos.stream()
                .anyMatch(e -> e.idempotencyKey().equals(envio.idempotencyKey()));
        if (!repetido) {
            recibidos.add(envio);
        }
    }

    @Override
    public synchronized void recorrer(UUID encuestaId, Consumer<Envio> consumidor) {
        recibidos.stream().filter(e -> e.encuestaId().equals(encuestaId)).toList().forEach(consumidor);
    }

    @Override
    public synchronized Map<UUID, Long> contarPorEncuesta() {
        return recibidos.stream().collect(Collectors.groupingBy(Envio::encuestaId, Collectors.counting()));
    }
}
