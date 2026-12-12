package org.servicio;

import org.guardador.GuardadorDeRespuestas;
import org.modelo.Encuesta;
import org.modelo.Envio;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;
import org.modelo.Pregunta;
import org.modelo.ValorRespuesta;
import org.persistencia.LectorDeEnvios;
import org.persistencia.RepositorioEncuestas;
import org.serializadores.DatosPregunta;
import org.serializadores.EncuestaEditable;
import org.serializadores.ExportadorCSV;
import org.serializadores.Pedidos;
import org.serializadores.ResumenEncuesta;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Reglas de negocio de las encuestas. No sabe nada de HTTP: el servidor traduce
 * sus excepciones ({@link ErrorDeNegocio}) a códigos de estado.
 */
public class ServicioEncuestas {

    public static final int MAXIMO_ENCUESTAS_POR_ZIP = 50;
    private static final String NO_DISPONIBLE = "Encuesta no disponible";

    private final RepositorioEncuestas repositorio;
    private final GuardadorDeRespuestas guardador;
    private final LectorDeEnvios lector;
    private final Clock reloj;

    public ServicioEncuestas(RepositorioEncuestas repositorio, GuardadorDeRespuestas guardador,
                             LectorDeEnvios lector, Clock reloj) {
        this.repositorio = repositorio;
        this.guardador = guardador;
        this.lector = lector;
        this.reloj = reloj;
    }

    // ---------- Admin ----------

    public List<ResumenEncuesta> listar() {
        Map<UUID, Long> conteos = lector.contarPorEncuesta();
        return repositorio.listar().stream()
                .map(e -> ResumenEncuesta.desde(e, conteos.getOrDefault(e.id(), 0L)))
                .toList();
    }

    public Encuesta buscar(UUID id) {
        return repositorio.buscarPorId(id).orElseThrow(() -> new ErrorDeNegocio.NoEncontrada("No existe la encuesta"));
    }

    public long cantidadDeEnvios(UUID id) {
        return lector.contarPorEncuesta().getOrDefault(id, 0L);
    }

    public Encuesta crear(EncuestaEditable datos, String autor) {
        Encuesta encuesta = new Encuesta(UUID.randomUUID(), GeneradorDeSlug.nuevo(), limpiar(datos.titulo()),
                datos.descripcion(), EstadoEncuesta.BORRADOR, datos.formatoExport(), reloj.instant(), null, autor,
                preguntasDesde(datos, Set.of()));
        exigirDefinicionValida(encuesta);
        repositorio.guardar(encuesta);
        return encuesta;
    }

    /** Solo se puede editar un borrador: publicada, el esquema queda congelado para que el CSV sea consistente. */
    public Encuesta actualizar(UUID id, EncuestaEditable datos) {
        Encuesta actual = buscar(id);
        if (!actual.estado().sePuedeEditar()) {
            throw new ErrorDeNegocio.Conflicto("Solo se pueden editar encuestas en borrador. Duplicala para hacer cambios.");
        }
        Encuesta nueva = new Encuesta(actual.id(), actual.slug(), limpiar(datos.titulo()), datos.descripcion(),
                EstadoEncuesta.BORRADOR, datos.formatoExport(), actual.creadaEn(), null, actual.creadaPor(),
                preguntasDesde(datos, idsDe(actual)));
        exigirDefinicionValida(nueva);
        repositorio.guardar(nueva);
        return nueva;
    }

    /** BORRADOR → PUBLICADA, o reabrir CERRADA → PUBLICADA. */
    public Encuesta publicar(UUID id) {
        Encuesta actual = buscar(id);
        if (!actual.estado().sePuedePublicar()) {
            throw new ErrorDeNegocio.Conflicto("La encuesta ya está publicada");
        }
        if (actual.preguntas().isEmpty()) {
            throw new ErrorDeNegocio.DatosInvalidos("No se puede publicar una encuesta sin preguntas", List.of());
        }
        exigirDefinicionValida(actual);
        Instant publicadaEn = actual.publicadaEn() == null ? reloj.instant() : actual.publicadaEn();
        Encuesta publicada = actual.conEstado(EstadoEncuesta.PUBLICADA, publicadaEn);
        repositorio.guardar(publicada);
        return publicada;
    }

    public Encuesta cerrar(UUID id) {
        Encuesta actual = buscar(id);
        if (!actual.estado().sePuedeCerrar()) {
            throw new ErrorDeNegocio.Conflicto("Solo se puede cerrar una encuesta publicada");
        }
        Encuesta cerrada = actual.conEstado(EstadoEncuesta.CERRADA, actual.publicadaEn());
        repositorio.guardar(cerrada);
        return cerrada;
    }

    public Encuesta duplicar(UUID id, String autor) {
        Encuesta copia = buscar(id).duplicar(UUID.randomUUID(), GeneradorDeSlug.nuevo(), reloj.instant(), autor);
        repositorio.guardar(copia);
        return copia;
    }

    /** Se puede cambiar en cualquier estado: solo afecta cómo se exporta, no lo guardado. */
    public Encuesta cambiarFormatoExport(UUID id, FormatoExport formato) {
        if (formato == null) {
            throw new ErrorDeNegocio.DatosInvalidos("Falta el formato", List.of());
        }
        Encuesta actualizada = buscar(id).conFormatoExport(formato);
        repositorio.guardar(actualizada);
        return actualizada;
    }

    public void exportarCsv(UUID id, Writer salida) {
        Encuesta encuesta = buscar(id);
        ExportadorCSV exportador = new ExportadorCSV(encuesta, salida);
        lector.recorrer(id, exportador::escribir);
        exportador.terminar();
    }

    /**
     * Valida un pedido de exportación en bulk y devuelve las encuestas (sin repetir).
     * Se llama antes de empezar a escribir la respuesta, para poder contestar 400/404 limpio.
     */
    public List<Encuesta> encuestasParaExportar(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ErrorDeNegocio.DatosInvalidos("Elegí al menos una encuesta", List.of());
        }
        List<UUID> unicos = new ArrayList<>(new LinkedHashSet<>(ids));
        if (unicos.size() > MAXIMO_ENCUESTAS_POR_ZIP) {
            throw new ErrorDeNegocio.DatosInvalidos("Se pueden exportar hasta " + MAXIMO_ENCUESTAS_POR_ZIP
                    + " encuestas a la vez", List.of());
        }
        return unicos.stream().map(this::buscar).toList();
    }

    /** ZIP con un CSV por encuesta (cada encuesta tiene columnas distintas, no se pueden mezclar en uno). */
    public void exportarZip(List<Encuesta> encuestas, OutputStream salida) {
        try {
            ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8);
            Writer escritor = new OutputStreamWriter(zip, StandardCharsets.UTF_8);
            for (Encuesta encuesta : encuestas) {
                zip.putNextEntry(new ZipEntry(nombreDeArchivo(encuesta)));
                ExportadorCSV exportador = new ExportadorCSV(encuesta, escritor);
                lector.recorrer(encuesta.id(), exportador::escribir);
                exportador.terminar();
                escritor.flush();
                zip.closeEntry();
            }
            zip.finish();
            zip.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** "Prueba piloto" con slug "piloto" → "prueba-piloto_piloto.csv". */
    public static String nombreDeArchivo(Encuesta encuesta) {
        String sinTildes = Normalizer.normalize(encuesta.titulo(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String base = sinTildes.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.length() > 40) {
            base = base.substring(0, 40).replaceAll("-$", "");
        }
        return (base.isEmpty() ? "encuesta" : base) + "_" + encuesta.slug() + ".csv";
    }

    // ---------- Público ----------

    /** Solo las publicadas son visibles; borradores y cerradas dan el mismo 404 para no revelar nada. */
    public Encuesta publica(String slug) {
        Encuesta encuesta = repositorio.buscarPorSlug(slug)
                .orElseThrow(() -> new ErrorDeNegocio.NoEncontrada(NO_DISPONIBLE));
        if (!encuesta.aceptaRespuestas()) {
            throw new ErrorDeNegocio.NoEncontrada(NO_DISPONIBLE);
        }
        return encuesta;
    }

    public void registrarEnvio(String slug, Pedidos.Envio pedido) {
        Encuesta encuesta = publica(slug);
        List<ValorRespuesta> valores = pedido.respuestas() == null ? List.of() : pedido.respuestas();
        Map<String, List<String>> errores = encuesta.validar(valores);
        if (!errores.isEmpty()) {
            throw new ErrorDeNegocio.DatosInvalidos("Hay respuestas inválidas", errores);
        }
        UUID clave = pedido.idempotencyKey() == null ? UUID.randomUUID() : pedido.idempotencyKey();
        guardador.guardar(new Envio(UUID.randomUUID(), encuesta.id(), clave, reloj.instant(),
                encuesta.normalizar(valores)));
    }

    // ---------- Auxiliares ----------

    /**
     * Arma las preguntas que mandó el editor. Los ids los decide el servidor: solo se conserva
     * el id de una pregunta que ya pertenece a esta encuesta (idsPropios); cualquier otro se
     * reemplaza por uno nuevo. Así un id copiado de otra encuesta no puede pisar ni perder preguntas.
     */
    private static List<Pregunta> preguntasDesde(EncuestaEditable datos, Set<UUID> idsPropios) {
        List<Pregunta> preguntas = new ArrayList<>();
        List<DatosPregunta> recibidas = datos.preguntas() == null ? List.of() : datos.preguntas();
        Set<UUID> usados = new HashSet<>();
        try {
            for (int i = 0; i < recibidas.size(); i++) {
                DatosPregunta recibida = recibidas.get(i);
                UUID id = recibida.id();
                if (id == null || !idsPropios.contains(id) || !usados.add(id)) {
                    id = UUID.randomUUID();
                }
                preguntas.add(new DatosPregunta(id, recibida.codigo(), recibida.tipo(), recibida.enunciado(),
                        recibida.obligatoria(), recibida.opciones(), recibida.reglas()).aPregunta(i + 1));
            }
        } catch (IllegalArgumentException e) {
            throw new ErrorDeNegocio.DatosInvalidos(e.getMessage(), List.of(e.getMessage()));
        }
        return preguntas;
    }

    private static Set<UUID> idsDe(Encuesta encuesta) {
        return encuesta.preguntas().stream().map(Pregunta::id).collect(Collectors.toSet());
    }

    private static void exigirDefinicionValida(Encuesta encuesta) {
        List<String> errores = encuesta.validarDefinicion();
        if (!errores.isEmpty()) {
            throw new ErrorDeNegocio.DatosInvalidos("La encuesta tiene errores", errores);
        }
    }

    private static String limpiar(String texto) {
        return texto == null ? null : texto.strip();
    }
}
