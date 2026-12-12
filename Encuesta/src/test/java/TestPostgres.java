import org.config.ConexionDb;
import org.guardador.GuardadorPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.modelo.Encuesta;
import org.modelo.Envio;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;
import org.persistencia.BaseDeDatos;
import org.persistencia.LectorDeEnviosPostgres;
import org.persistencia.RepositorioEncuestasPostgres;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Repositorios contra un Postgres real (Testcontainers levanta uno en Docker).
 * Si no hay Docker disponible, estos tests se saltean.
 */
@Testcontainers(disabledWithoutDocker = true)
public class TestPostgres {

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    private static BaseDeDatos base;
    private static RepositorioEncuestasPostgres repositorio;
    private static GuardadorPostgres guardador;
    private static LectorDeEnviosPostgres lector;

    @BeforeAll
    static void levantar() {
        POSTGRES.start();
        // Con seeder, para probar que el piloto se carga.
        base = new BaseDeDatos(new ConexionDb(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()), true);
        repositorio = new RepositorioEncuestasPostgres(base.jdbi());
        guardador = new GuardadorPostgres(base.jdbi());
        lector = new LectorDeEnviosPostgres(base.jdbi());
    }

    @AfterAll
    static void bajar() {
        base.close();
        POSTGRES.stop();
    }

    /**
     * Los fixtures usan ids de pregunta fijos (para armar respuestas fácil); en la base los ids
     * son globales, así que cada test que guarda una encuesta nueva necesita ids propios.
     */
    private static Encuesta conIdsNuevos(Encuesta encuesta) {
        Encuesta copia = encuesta.duplicar(encuesta.id(), encuesta.slug(), encuesta.creadaEn(), encuesta.creadaPor());
        return new Encuesta(copia.id(), copia.slug(), encuesta.titulo(), encuesta.descripcion(), encuesta.estado(),
                encuesta.formatoExport(), encuesta.creadaEn(), encuesta.publicadaEn(), encuesta.creadaPor(),
                copia.preguntas());
    }

    @Test
    void unIdDePreguntaRepetidoEnUnBorradorFallaEnVezDePerderla() {
        Encuesta original = conIdsNuevos(Fixtures.encuesta(EstadoEncuesta.BORRADOR, FormatoExport.CODIGO));
        repositorio.guardar(original);
        // Otra encuesta que reutiliza los mismos ids de pregunta.
        Encuesta otra = new Encuesta(UUID.randomUUID(), "otra" + UUID.randomUUID().toString().substring(0, 6),
                "Otra", "", EstadoEncuesta.BORRADOR, FormatoExport.CODIGO, Fixtures.AHORA, null, null,
                original.preguntas());
        Assertions.assertThrows(RuntimeException.class, () -> repositorio.guardar(otra));
        Assertions.assertTrue(repositorio.buscarPorId(otra.id()).isEmpty(), "La transacción se deshace entera");
    }

    @Test
    void elSeederCargaElPiloto() {
        Encuesta piloto = repositorio.buscarPorSlug("piloto").orElseThrow();
        Assertions.assertEquals(EstadoEncuesta.PUBLICADA, piloto.estado());
        Assertions.assertEquals(List.of("P1", "P2", "P3", "P4", "P5", "P6"),
                piloto.preguntas().stream().map(p -> p.codigo()).toList());
        Assertions.assertEquals(List.of("Cerrada", "Abierta", "Cerrada", "Cerrada", "Semi-Cerrada", "Semi-Multiple"),
                piloto.preguntas().stream().map(p -> p.tipo()).toList());
        Assertions.assertEquals(24, piloto.preguntas().get(3).opciones().size());
        Assertions.assertTrue(piloto.preguntas().get(4).opciones().get(4).abreTexto(), "P5 Otro abre texto");
        Assertions.assertTrue(piloto.validarDefinicion().isEmpty(), piloto.validarDefinicion().toString());
    }

    @Test
    void elSeederEsIdempotente() {
        // Volver a migrar (como en cada reinicio) no duplica nada.
        new BaseDeDatos(new ConexionDb(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()), true).close();
        long pilotos = repositorio.listar().stream().filter(e -> e.slug().equals("piloto")).count();
        Assertions.assertEquals(1, pilotos);
        Assertions.assertEquals(6, repositorio.buscarPorSlug("piloto").orElseThrow().preguntas().size());
    }

    @Test
    void guardarYLeerUnaEncuesta() {
        Encuesta encuesta = conIdsNuevos(Fixtures.encuesta(EstadoEncuesta.BORRADOR, FormatoExport.AMBOS));
        repositorio.guardar(encuesta);
        Encuesta leida = repositorio.buscarPorId(encuesta.id()).orElseThrow();
        Assertions.assertEquals(encuesta.titulo(), leida.titulo());
        Assertions.assertEquals(FormatoExport.AMBOS, leida.formatoExport());
        Assertions.assertEquals(encuesta.preguntas().size(), leida.preguntas().size());
        for (int i = 0; i < encuesta.preguntas().size(); i++) {
            Assertions.assertEquals(encuesta.preguntas().get(i).tipo(), leida.preguntas().get(i).tipo());
            Assertions.assertEquals(encuesta.preguntas().get(i).opciones(), leida.preguntas().get(i).opciones());
            Assertions.assertEquals(encuesta.preguntas().get(i).reglas(), leida.preguntas().get(i).reglas());
        }
    }

    @Test
    void editarUnBorradorReemplazaLasPreguntas() {
        Encuesta encuesta = conIdsNuevos(Fixtures.encuesta(EstadoEncuesta.BORRADOR, FormatoExport.CODIGO));
        repositorio.guardar(encuesta);
        Encuesta conMenos = new Encuesta(encuesta.id(), encuesta.slug(), "Editada", "", EstadoEncuesta.BORRADOR,
                FormatoExport.CODIGO, encuesta.creadaEn(), null, null, encuesta.preguntas().subList(0, 2));
        repositorio.guardar(conMenos);
        Encuesta leida = repositorio.buscarPorId(encuesta.id()).orElseThrow();
        Assertions.assertEquals("Editada", leida.titulo());
        Assertions.assertEquals(2, leida.preguntas().size());
    }

    @Test
    void enviosIdempotentesYLecturaAgrupada() {
        Encuesta encuesta = Fixtures.encuesta(EstadoEncuesta.PUBLICADA, FormatoExport.CODIGO);
        repositorio.guardar(encuesta);
        UUID clave = UUID.randomUUID();
        Envio envio = new Envio(UUID.randomUUID(), encuesta.id(), clave, Fixtures.AHORA,
                encuesta.normalizar(Fixtures.respuestasValidas()));
        guardador.guardar(envio);
        // Mismo idempotencyKey, otro id: no se guarda de nuevo.
        guardador.guardar(new Envio(UUID.randomUUID(), encuesta.id(), clave, Fixtures.AHORA, envio.respuestas()));
        guardador.guardar(new Envio(UUID.randomUUID(), encuesta.id(), UUID.randomUUID(), Fixtures.AHORA.plusSeconds(5),
                encuesta.normalizar(Fixtures.respuestasValidas())));

        List<Envio> leidos = new ArrayList<>();
        lector.recorrer(encuesta.id(), leidos::add);
        Assertions.assertEquals(2, leidos.size());
        Assertions.assertEquals(envio.id(), leidos.get(0).id());
        Assertions.assertEquals(4, leidos.get(0).respuestas().size());
        Assertions.assertEquals(2L, lector.contarPorEncuesta().get(encuesta.id()));

        var redes = leidos.get(0).respuestas().stream()
                .filter(r -> r.preguntaId().equals(Fixtures.P_REDES)).findFirst().orElseThrow();
        Assertions.assertEquals(List.of(2, 5), redes.opciones());
        Assertions.assertEquals("Mastodon", redes.texto());
        var edad = leidos.get(0).respuestas().stream()
                .filter(r -> r.preguntaId().equals(Fixtures.P_EDAD)).findFirst().orElseThrow();
        Assertions.assertEquals(0, edad.numero().compareTo(java.math.BigDecimal.valueOf(30)));
    }
}
