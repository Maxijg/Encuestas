package org.serializadores;

import org.modelo.FormatoExport;
import org.modelo.ValorRespuesta;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Cuerpos de pedidos y respuestas chicos de la API, agrupados para no tener un archivo por cada uno. */
public final class Pedidos {

    private Pedidos() {
    }

    /**
     * Envío de una encuesta. idempotencyKey lo genera el navegador una vez por formulario.
     * website es un "honeypot": un campo oculto que una persona nunca completa; si viene con algo, es un bot.
     */
    public record Envio(UUID idempotencyKey, List<ValorRespuesta> respuestas, String website) {
    }

    /** Descarga en bulk: ids de las encuestas a incluir en el ZIP. */
    public record Exportacion(List<UUID> encuestaIds) {
    }

    /** credential = ID token que devuelve el botón de Google. */
    public record Login(String credential) {
    }

    public record Sesion(String token, String email, Instant expira) {
    }

    public record CambioFormato(FormatoExport formatoExport) {
    }

    /** Cuerpo de todos los errores de la API. errores: por id de pregunta (o "general"). */
    public record Error(String error, Object errores) {
    }
}
