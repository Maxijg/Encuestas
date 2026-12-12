package org.persistencia;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.config.ConexionDb;
import org.flywaydb.core.Flyway;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.postgres.PostgresPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Pool de conexiones (HikariCP) + migraciones (Flyway) + acceso SQL (Jdbi).
 *
 * <p>Al construirse aplica las migraciones pendientes:
 * <ul>
 *   <li>{@code db/migration}: esquema (V1__..., V2__...). Corre en todos los entornos.</li>
 *   <li>{@code db/seed}: datos de prueba (R__...). Solo si {@code sembrar} es true,
 *       que {@link org.config.Configuracion} nunca permite en prod.</li>
 * </ul>
 */
public final class BaseDeDatos implements AutoCloseable {

    public static final String MIGRACIONES = "classpath:db/migration";
    public static final String SEMILLAS = "classpath:db/seed";

    private static final Logger LOG = LoggerFactory.getLogger(BaseDeDatos.class);

    private final HikariDataSource dataSource;
    private final Jdbi jdbi;

    public BaseDeDatos(ConexionDb conexion, boolean sembrar) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(conexion.urlJdbc());
        if (conexion.usuario() != null) {
            config.setUsername(conexion.usuario());
        }
        if (conexion.clave() != null) {
            config.setPassword(conexion.clave());
        }
        // Neon free admite pocas conexiones y el tráfico es bajo: 5 alcanza y sobra.
        config.setMaximumPoolSize(5);
        config.setPoolName("encuestas");
        this.dataSource = new HikariDataSource(config);

        List<String> ubicaciones = ubicacionesDeMigracion(sembrar);
        LOG.info("Aplicando migraciones desde {}", ubicaciones);
        Flyway.configure()
                .dataSource(dataSource)
                .locations(ubicaciones.toArray(String[]::new))
                .load()
                .migrate();

        this.jdbi = Jdbi.create(dataSource).installPlugin(new PostgresPlugin());
    }

    /** Qué carpetas de migraciones se aplican. Es estático para poder testearlo sin base. */
    public static List<String> ubicacionesDeMigracion(boolean sembrar) {
        List<String> ubicaciones = new ArrayList<>();
        ubicaciones.add(MIGRACIONES);
        if (sembrar) {
            ubicaciones.add(SEMILLAS);
        }
        return ubicaciones;
    }

    public Jdbi jdbi() {
        return jdbi;
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
