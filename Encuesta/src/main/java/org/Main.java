package org;

import io.javalin.Javalin;
import org.auth.ServicioJwt;
import org.auth.VerificadorGoogle;
import org.auth.VerificadorGoogleReal;
import org.config.Configuracion;
import org.config.Entorno;
import org.guardador.GuardadorPostgres;
import org.persistencia.BaseDeDatos;
import org.persistencia.LectorDeEnviosPostgres;
import org.persistencia.RepositorioEncuestasPostgres;
import org.servicio.ServicioEncuestas;
import org.servidor.EncuestaServer;
import org.servidor.LimitadorDeEnvios;
import org.servidor.ReactLauncher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

/**
 * Punto de entrada. Lee la configuración, conecta la base (aplicando migraciones y,
 * en dev/preview, el seeder), arma el servidor y lo arranca.
 * En dev además levanta el front con ReactLauncher (se apaga con LAUNCH_FRONTEND=false).
 */
public class Main {

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);
    private static final String FRONTEND_DIR = "../Frontend"; // relativo a Encuesta/

    public static void main(String[] args) throws Exception {
        Configuracion config = Configuracion.desdeEntorno();
        LOG.info("Entorno {} · base {} · seeder {}", config.entorno(), config.db(), config.sembrar() ? "sí" : "no");

        BaseDeDatos base = new BaseDeDatos(config.db(), config.sembrar());
        Clock reloj = Clock.systemUTC();

        LectorDeEnviosPostgres lector = new LectorDeEnviosPostgres(base.jdbi());
        ServicioEncuestas servicio = new ServicioEncuestas(
                new RepositorioEncuestasPostgres(base.jdbi()),
                new GuardadorPostgres(base.jdbi()),
                lector,
                reloj);

        EncuestaServer server = new EncuestaServer(
                servicio,
                new ServicioJwt(config.jwtSecret(), reloj),
                verificadorGoogle(config),
                config::esAdmin,
                config.frontendUrls(),
                new LimitadorDeEnvios(10, Duration.ofMinutes(1), reloj),
                config.proxiesConfiables());
        Javalin app = server.create();
        server.start(app, config.puerto());

        Optional<Process> front = Optional.empty();
        if (config.lanzarFrontend() && config.entorno() == Entorno.DEV) {
            try {
                front = Optional.of(new ReactLauncher(FRONTEND_DIR).start());
                LOG.info("Front en http://localhost:5175 · encuesta de ejemplo: http://localhost:5175/e/piloto");
            } catch (Exception e) {
                LOG.warn("No se pudo levantar el front ({}). Corré `npm run dev` en Frontend/.", e.getMessage());
            }
        }

        Optional<Process> procesoFront = front;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOG.info("Apagando...");
            procesoFront.ifPresent(Process::destroy);
            app.stop();
            base.close();
        }));
    }

    private static VerificadorGoogle verificadorGoogle(Configuracion config) {
        if (config.googleClientId().isBlank()) {
            LOG.warn("GOOGLE_CLIENT_ID no está configurado: el login del admin no va a funcionar.");
            return token -> Optional.empty();
        }
        return new VerificadorGoogleReal(config.googleClientId());
    }
}
