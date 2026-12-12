package org.config;

import io.github.cdimascio.dotenv.Dotenv;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Configuración leída de variables de entorno (y de Encuesta/.env si existe, solo útil en local).
 * En dev todo tiene valores por defecto para que alcance con `docker compose up db` + `./gradlew run`.
 */
public record Configuracion(
        Entorno entorno,
        int puerto,
        ConexionDb db,
        String googleClientId,
        Set<String> adminEmails,
        String jwtSecret,
        List<String> frontendUrls,
        boolean sembrar,
        boolean lanzarFrontend,
        int proxiesConfiables
) {
    static final String JWT_SECRET_DEV = "secreto-solo-para-desarrollo-local-no-usar-en-prod";
    static final String FRONTEND_DEV = "http://localhost:5175";

    public static Configuracion desdeEntorno() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().ignoreIfMalformed().load();
        return desde(dotenv::get);
    }

    public static Configuracion desde(Function<String, String> variables) {
        Entorno entorno = Entorno.desde(variables.apply("ENV"));
        boolean dev = entorno == Entorno.DEV;

        int puerto = Integer.parseInt(valor(variables, "PORT", "8080"));

        String url = valor(variables, "DATABASE_URL", dev ? ConexionDb.URL_LOCAL : null);
        if (url == null) {
            throw new IllegalStateException("Falta DATABASE_URL");
        }
        ConexionDb db = ConexionDb.desde(url,
                valor(variables, "DB_USER", dev && url.equals(ConexionDb.URL_LOCAL) ? "encuestas" : null),
                valor(variables, "DB_PASSWORD", dev && url.equals(ConexionDb.URL_LOCAL) ? "encuestas" : null));

        String jwtSecret = valor(variables, "JWT_SECRET", dev ? JWT_SECRET_DEV : null);
        if (jwtSecret == null || jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET tiene que tener al menos 32 caracteres");
        }

        String seed = valor(variables, "SEED", null);
        boolean sembrar = seed == null ? entorno != Entorno.PROD : Boolean.parseBoolean(seed);
        if (sembrar && entorno == Entorno.PROD) {
            throw new IllegalStateException("El seeder no se puede usar en prod (SEED=true con ENV=prod)");
        }

        boolean lanzarFrontend = dev && Boolean.parseBoolean(valor(variables, "LAUNCH_FRONTEND", "true"));

        // Cuántos proxies propios (p.ej. el balanceador de Render) agregan una entrada al final
        // de X-Forwarded-For. En dev no hay proxy: se usa la IP de la conexión. Ver ADR 020.
        int proxiesConfiables = Integer.parseInt(valor(variables, "TRUSTED_PROXY_HOPS", dev ? "0" : "1"));
        if (proxiesConfiables < 0) {
            throw new IllegalStateException("TRUSTED_PROXY_HOPS no puede ser negativo");
        }

        return new Configuracion(
                entorno,
                puerto,
                db,
                valor(variables, "GOOGLE_CLIENT_ID", ""),
                lista(valor(variables, "ADMIN_EMAILS", "")).stream()
                        .map(String::toLowerCase)
                        .collect(Collectors.toUnmodifiableSet()),
                jwtSecret,
                lista(valor(variables, "FRONTEND_URL", dev ? FRONTEND_DEV : "")),
                sembrar,
                lanzarFrontend,
                proxiesConfiables);
    }

    /** Sin el secreto del JWT, para que nunca termine en un log. */
    @Override
    public String toString() {
        return "Configuracion[entorno=" + entorno + ", puerto=" + puerto + ", db=" + db
                + ", admins=" + adminEmails.size() + ", frontend=" + frontendUrls
                + ", sembrar=" + sembrar + ", lanzarFrontend=" + lanzarFrontend
                + ", proxiesConfiables=" + proxiesConfiables + "]";
    }

    public boolean esAdmin(String email) {
        return email != null && adminEmails.contains(email.strip().toLowerCase());
    }

    private static String valor(Function<String, String> variables, String nombre, String porDefecto) {
        String valor = variables.apply(nombre);
        return valor == null || valor.isBlank() ? porDefecto : valor.strip();
    }

    private static List<String> lista(String valor) {
        return Arrays.stream(valor.split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
