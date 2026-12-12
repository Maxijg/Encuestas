package org.persistencia;

import com.fasterxml.jackson.core.type.TypeReference;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.modelo.Encuesta;
import org.modelo.EstadoEncuesta;
import org.modelo.FabricaDePreguntas;
import org.modelo.FormatoExport;
import org.modelo.Opcion;
import org.modelo.Pregunta;
import org.modelo.reglas.ReglasPregunta;
import org.serializadores.Json;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Encuestas y preguntas en Postgres. Las opciones y reglas de cada pregunta van en columnas
 * jsonb: son estructuras chicas que siempre se leen junto con la pregunta.
 */
public class RepositorioEncuestasPostgres implements RepositorioEncuestas {

    private static final TypeReference<List<Opcion>> LISTA_OPCIONES = new TypeReference<>() {
    };

    private final Jdbi jdbi;

    public RepositorioEncuestasPostgres(Jdbi jdbi) {
        this.jdbi = jdbi;
    }

    @Override
    public void guardar(Encuesta encuesta) {
        jdbi.useTransaction(handle -> {
            handle.createUpdate("""
                            INSERT INTO encuestas (id, slug, titulo, descripcion, estado, formato_export,
                                                   creada_en, publicada_en, creada_por)
                            VALUES (:id, :slug, :titulo, :descripcion, :estado, :formato,
                                    :creadaEn, :publicadaEn, :creadaPor)
                            ON CONFLICT (id) DO UPDATE SET
                                slug = EXCLUDED.slug,
                                titulo = EXCLUDED.titulo,
                                descripcion = EXCLUDED.descripcion,
                                estado = EXCLUDED.estado,
                                formato_export = EXCLUDED.formato_export,
                                publicada_en = EXCLUDED.publicada_en
                            """)
                    .bind("id", encuesta.id())
                    .bind("slug", encuesta.slug())
                    .bind("titulo", encuesta.titulo())
                    .bind("descripcion", encuesta.descripcion())
                    .bind("estado", encuesta.estado().name())
                    .bind("formato", encuesta.formatoExport().name())
                    .bind("creadaEn", timestamp(encuesta.creadaEn()))
                    .bind("publicadaEn", timestamp(encuesta.publicadaEn()))
                    .bind("creadaPor", encuesta.creadaPor())
                    .execute();

            boolean borrador = encuesta.estado() == EstadoEncuesta.BORRADOR;
            if (borrador) {
                // Un borrador no tiene envíos, así que se pueden reemplazar las preguntas sin romper nada.
                handle.createUpdate("DELETE FROM preguntas WHERE encuesta_id = :id")
                        .bind("id", encuesta.id())
                        .execute();
            }
            insertarPreguntas(handle, encuesta, !borrador);
        });
    }

    /**
     * Inserta las preguntas.
     * En un borrador se insertan todas y un id repetido falla (nunca se pierde una pregunta en silencio).
     * En una encuesta publicada/cerrada el esquema está congelado: las que ya existen se dejan como están.
     */
    private void insertarPreguntas(Handle handle, Encuesta encuesta, boolean ignorarExistentes) {
        String sql = """
                INSERT INTO preguntas (id, encuesta_id, posicion, codigo, tipo, enunciado,
                                       opciones, obligatoria, reglas)
                VALUES (:id, :encuestaId, :posicion, :codigo, :tipo, :enunciado,
                        CAST(:opciones AS jsonb), :obligatoria, CAST(:reglas AS jsonb))
                """ + (ignorarExistentes ? " ON CONFLICT (id) DO NOTHING" : "");
        int posicion = 1;
        for (Pregunta pregunta : encuesta.preguntas()) {
            handle.createUpdate(sql)
                    .bind("id", pregunta.id())
                    .bind("encuestaId", encuesta.id())
                    .bind("posicion", posicion++)
                    .bind("codigo", pregunta.codigo())
                    .bind("tipo", pregunta.tipo())
                    .bind("enunciado", pregunta.enunciado())
                    .bind("opciones", Json.escribir(pregunta.opciones()))
                    .bind("obligatoria", pregunta.obligatoria())
                    .bind("reglas", Json.escribir(pregunta.reglas()))
                    .execute();
        }
    }

    @Override
    public Optional<Encuesta> buscarPorId(UUID id) {
        return buscarUna("e.id = :valor", id);
    }

    @Override
    public Optional<Encuesta> buscarPorSlug(String slug) {
        return buscarUna("e.slug = :valor", slug);
    }

    private Optional<Encuesta> buscarUna(String condicion, Object valor) {
        return jdbi.withHandle(handle -> {
            List<FilaEncuesta> filas = handle.createQuery("SELECT * FROM encuestas e WHERE " + condicion)
                    .bind("valor", valor)
                    .map((rs, ctx) -> FilaEncuesta.desde(rs))
                    .list();
            if (filas.isEmpty()) {
                return Optional.<Encuesta>empty();
            }
            FilaEncuesta fila = filas.get(0);
            return Optional.of(fila.armar(preguntasDe(handle, List.of(fila.id)).getOrDefault(fila.id, List.of())));
        });
    }

    @Override
    public List<Encuesta> listar() {
        return jdbi.withHandle(handle -> {
            List<FilaEncuesta> filas = handle.createQuery("SELECT * FROM encuestas ORDER BY creada_en DESC")
                    .map((rs, ctx) -> FilaEncuesta.desde(rs))
                    .list();
            Map<UUID, List<Pregunta>> preguntas = preguntasDe(handle, filas.stream().map(f -> f.id).toList());
            List<Encuesta> encuestas = new ArrayList<>();
            for (FilaEncuesta fila : filas) {
                encuestas.add(fila.armar(preguntas.getOrDefault(fila.id, List.of())));
            }
            return encuestas;
        });
    }

    /** Preguntas de varias encuestas en una sola consulta, agrupadas y en orden. */
    private Map<UUID, List<Pregunta>> preguntasDe(Handle handle, List<UUID> encuestaIds) {
        Map<UUID, List<Pregunta>> resultado = new HashMap<>();
        if (encuestaIds.isEmpty()) {
            return resultado;
        }
        handle.createQuery("""
                        SELECT encuesta_id, id, codigo, tipo, enunciado, obligatoria,
                               opciones::text AS opciones, reglas::text AS reglas
                        FROM preguntas
                        WHERE encuesta_id IN (<ids>)
                        ORDER BY encuesta_id, posicion
                        """)
                .bindList("ids", encuestaIds)
                .map((rs, ctx) -> {
                    UUID encuestaId = rs.getObject("encuesta_id", UUID.class);
                    Pregunta pregunta = FabricaDePreguntas.crear(
                            rs.getString("tipo"),
                            rs.getObject("id", UUID.class),
                            rs.getString("codigo"),
                            rs.getString("enunciado"),
                            rs.getBoolean("obligatoria"),
                            Json.leer(rs.getString("opciones"), LISTA_OPCIONES),
                            Json.leer(rs.getString("reglas"), ReglasPregunta.class));
                    return Map.entry(encuestaId, pregunta);
                })
                .forEach(par -> resultado.computeIfAbsent(par.getKey(), k -> new ArrayList<>()).add(par.getValue()));
        return resultado;
    }

    static Timestamp timestamp(Instant instante) {
        return instante == null ? null : Timestamp.from(instante);
    }

    static Instant instante(ResultSet rs, String columna) throws SQLException {
        Timestamp ts = rs.getTimestamp(columna);
        return ts == null ? null : ts.toInstant();
    }

    /** Fila de la tabla encuestas, antes de sumarle las preguntas. */
    private record FilaEncuesta(UUID id, String slug, String titulo, String descripcion, String estado,
                                String formatoExport, Instant creadaEn, Instant publicadaEn, String creadaPor) {

        static FilaEncuesta desde(ResultSet rs) throws SQLException {
            return new FilaEncuesta(
                    rs.getObject("id", UUID.class),
                    rs.getString("slug"),
                    rs.getString("titulo"),
                    rs.getString("descripcion"),
                    rs.getString("estado"),
                    rs.getString("formato_export"),
                    instante(rs, "creada_en"),
                    instante(rs, "publicada_en"),
                    rs.getString("creada_por"));
        }

        Encuesta armar(List<Pregunta> preguntas) {
            return new Encuesta(id, slug, titulo, descripcion, EstadoEncuesta.valueOf(estado),
                    FormatoExport.valueOf(formatoExport), creadaEn, publicadaEn, creadaPor, preguntas);
        }
    }
}
