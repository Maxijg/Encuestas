import org.config.ConexionDb;
import org.config.Configuracion;
import org.config.Entorno;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.persistencia.BaseDeDatos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lectura de variables de entorno y reglas por entorno (sobre todo: el seeder nunca en prod). */
public class TestConfiguracion {

    private static final String SECRETO = "un-secreto-de-por-lo-menos-32-caracteres!!";

    private static Configuracion con(String... claveValor) {
        Map<String, String> variables = new HashMap<>();
        for (int i = 0; i < claveValor.length; i += 2) {
            variables.put(claveValor[i], claveValor[i + 1]);
        }
        return Configuracion.desde(variables::get);
    }

    @Test
    void devFuncionaSinConfigurarNada() {
        Configuracion config = con();
        Assertions.assertEquals(Entorno.DEV, config.entorno());
        Assertions.assertEquals(ConexionDb.URL_LOCAL, config.db().urlJdbc());
        Assertions.assertEquals("encuestas", config.db().usuario());
        Assertions.assertTrue(config.sembrar());
        Assertions.assertTrue(config.lanzarFrontend());
        Assertions.assertEquals(List.of("http://localhost:5175"), config.frontendUrls());
        Assertions.assertEquals(0, config.proxiesConfiables(), "En local no hay proxy delante");
    }

    @Test
    void prodNuncaSiembraNiLanzaElFront() {
        Configuracion config = con("ENV", "prod", "DATABASE_URL", "postgresql://u:p@host/db", "JWT_SECRET", SECRETO,
                "LAUNCH_FRONTEND", "true");
        Assertions.assertFalse(config.sembrar());
        Assertions.assertFalse(config.lanzarFrontend());
        Assertions.assertEquals(1, config.proxiesConfiables(), "Render tiene un proxy delante");
        Assertions.assertEquals(List.of(BaseDeDatos.MIGRACIONES), BaseDeDatos.ubicacionesDeMigracion(config.sembrar()));
    }

    @Test
    void prodConSeedTrueNoArranca() {
        Assertions.assertThrows(IllegalStateException.class, () -> con("ENV", "prod",
                "DATABASE_URL", "postgresql://u:p@host/db", "JWT_SECRET", SECRETO, "SEED", "true"));
    }

    @Test
    void previewSiembraPorDefecto() {
        Configuracion config = con("ENV", "preview", "DATABASE_URL", "postgresql://u:p@host/db", "JWT_SECRET", SECRETO);
        Assertions.assertTrue(config.sembrar());
        Assertions.assertFalse(config.lanzarFrontend());
        Assertions.assertEquals(List.of(BaseDeDatos.MIGRACIONES, BaseDeDatos.SEMILLAS),
                BaseDeDatos.ubicacionesDeMigracion(config.sembrar()));
    }

    @Test
    void fueraDeDevExigeBaseYSecreto() {
        Assertions.assertThrows(IllegalStateException.class, () -> con("ENV", "prod", "JWT_SECRET", SECRETO));
        Assertions.assertThrows(IllegalStateException.class,
                () -> con("ENV", "prod", "DATABASE_URL", "postgresql://u:p@host/db"));
        Assertions.assertThrows(IllegalStateException.class,
                () -> con("ENV", "prod", "DATABASE_URL", "postgresql://u:p@host/db", "JWT_SECRET", "corto"));
    }

    @Test
    void adminEmailsEsUnaListaSinImportarMayusculasNiEspacios() {
        Configuracion config = con("ADMIN_EMAILS", " Ana@Gmail.com ,bruno@gmail.com,, ");
        Assertions.assertEquals(Set.of("ana@gmail.com", "bruno@gmail.com"), config.adminEmails());
        Assertions.assertTrue(config.esAdmin("ANA@gmail.com"));
        Assertions.assertTrue(config.esAdmin(" bruno@gmail.com"));
        Assertions.assertFalse(config.esAdmin("otro@gmail.com"));
        Assertions.assertFalse(config.esAdmin(null));
    }

    @Test
    void convierteLaUrlDeNeonAJdbc() {
        ConexionDb db = ConexionDb.desde(
                "postgresql://usuario:cl%40ve@ep-algo-123.sa-east-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require",
                null, null);
        Assertions.assertEquals("jdbc:postgresql://ep-algo-123.sa-east-1.aws.neon.tech/neondb?sslmode=require",
                db.urlJdbc());
        Assertions.assertEquals("usuario", db.usuario());
        Assertions.assertEquals("cl@ve", db.clave());
        Assertions.assertFalse(db.toString().contains("cl@ve"), "La clave no debe salir en logs");
    }

    @Test
    void toStringNoMuestraElSecreto() {
        Assertions.assertFalse(con("JWT_SECRET", SECRETO).toString().contains(SECRETO));
    }
}
