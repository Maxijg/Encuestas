package org.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Datos de conexión JDBC. Acepta el formato que da Neon/Render
 * (postgresql://usuario:clave@host/db?sslmode=require) y también jdbc:postgresql://...
 */
public record ConexionDb(String urlJdbc, String usuario, String clave) {

    public static final String URL_LOCAL = "jdbc:postgresql://localhost:5433/encuestas";

    @Override
    public String toString() {
        return "ConexionDb[" + urlJdbc + ", usuario=" + usuario + "]";
    }

    public static ConexionDb desde(String url, String usuario, String clave) {
        if (url.startsWith("jdbc:")) {
            return new ConexionDb(url, usuario, clave);
        }
        if (!url.startsWith("postgres://") && !url.startsWith("postgresql://")) {
            throw new IllegalArgumentException("DATABASE_URL tiene que empezar con postgresql:// o jdbc:postgresql://");
        }
        URI uri = URI.create(url);
        String usuarioUrl = null;
        String claveUrl = null;
        if (uri.getRawUserInfo() != null) {
            String[] partes = uri.getRawUserInfo().split(":", 2);
            usuarioUrl = decodificar(partes[0]);
            claveUrl = partes.length > 1 ? decodificar(partes[1]) : null;
        }
        String host = uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host).append(uri.getRawPath());
        String query = filtrarParametros(uri.getRawQuery());
        if (!query.isEmpty()) {
            jdbc.append('?').append(query);
        }
        return new ConexionDb(jdbc.toString(),
                usuario != null ? usuario : usuarioUrl,
                clave != null ? clave : claveUrl);
    }

    /** pgjdbc no entiende channel_binding (lo agrega Neon); el resto se pasa tal cual. */
    private static String filtrarParametros(String query) {
        if (query == null || query.isBlank()) {
            return "";
        }
        List<String> parametros = new ArrayList<>();
        for (String parametro : query.split("&")) {
            if (!parametro.startsWith("channel_binding=")) {
                parametros.add(parametro);
            }
        }
        return String.join("&", parametros);
    }

    private static String decodificar(String valor) {
        return URLDecoder.decode(valor, StandardCharsets.UTF_8);
    }
}
