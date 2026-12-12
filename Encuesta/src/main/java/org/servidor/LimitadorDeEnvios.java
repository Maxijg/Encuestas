package org.servidor;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Límite de envíos por IP con ventana deslizante, en memoria.
 * La IP se usa solo acá y nunca se guarda en la base (las respuestas son anónimas).
 * Al ser en memoria, se reinicia con cada deploy; alcanza para frenar abusos simples.
 */
public class LimitadorDeEnvios {

    private final int maximo;
    private final Duration ventana;
    private final Clock reloj;
    private final Map<String, Deque<Long>> pedidos = new ConcurrentHashMap<>();

    public LimitadorDeEnvios(int maximo, Duration ventana, Clock reloj) {
        this.maximo = maximo;
        this.ventana = ventana;
        this.reloj = reloj;
    }

    /** true si la clave (IP) todavía puede enviar; registra el intento. */
    public boolean permitir(String clave) {
        long ahora = reloj.millis();
        long desde = ahora - ventana.toMillis();
        if (pedidos.size() > 10_000) {
            limpiar(desde);
        }
        Deque<Long> marcas = pedidos.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (marcas) {
            while (!marcas.isEmpty() && marcas.peekFirst() < desde) {
                marcas.pollFirst();
            }
            if (marcas.size() >= maximo) {
                return false;
            }
            marcas.addLast(ahora);
            return true;
        }
    }

    private void limpiar(long desde) {
        pedidos.entrySet().removeIf(entrada -> {
            synchronized (entrada.getValue()) {
                Long ultima = entrada.getValue().peekLast();
                return ultima == null || ultima < desde;
            }
        });
    }
}
