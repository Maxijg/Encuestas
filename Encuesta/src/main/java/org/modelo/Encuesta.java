package org.modelo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Definición de una encuesta: datos generales, estado y preguntas en orden.
 * Es inmutable: los cambios devuelven una encuesta nueva.
 */
public final class Encuesta {

    public static final String ERROR_GENERAL = "general";

    private final UUID id;
    private final String slug;
    private final String titulo;
    private final String descripcion;
    private final EstadoEncuesta estado;
    private final FormatoExport formatoExport;
    private final Instant creadaEn;
    private final Instant publicadaEn;
    private final String creadaPor;
    private final List<Pregunta> preguntas;

    public Encuesta(UUID id, String slug, String titulo, String descripcion, EstadoEncuesta estado,
                    FormatoExport formatoExport, Instant creadaEn, Instant publicadaEn, String creadaPor,
                    List<Pregunta> preguntas) {
        this.id = id;
        this.slug = slug;
        this.titulo = titulo;
        this.descripcion = descripcion == null ? "" : descripcion;
        this.estado = estado;
        this.formatoExport = formatoExport == null ? FormatoExport.CODIGO : formatoExport;
        this.creadaEn = creadaEn;
        this.publicadaEn = publicadaEn;
        this.creadaPor = creadaPor;
        this.preguntas = List.copyOf(preguntas);
    }

    public UUID id() { return id; }
    public String slug() { return slug; }
    public String titulo() { return titulo; }
    public String descripcion() { return descripcion; }
    public EstadoEncuesta estado() { return estado; }
    public FormatoExport formatoExport() { return formatoExport; }
    public Instant creadaEn() { return creadaEn; }
    public Instant publicadaEn() { return publicadaEn; }
    public String creadaPor() { return creadaPor; }
    public List<Pregunta> preguntas() { return preguntas; }

    public boolean aceptaRespuestas() {
        return estado == EstadoEncuesta.PUBLICADA;
    }

    public Optional<Pregunta> pregunta(UUID preguntaId) {
        return preguntas.stream().filter(p -> p.id().equals(preguntaId)).findFirst();
    }

    public Encuesta conEstado(EstadoEncuesta nuevoEstado, Instant nuevaPublicadaEn) {
        return new Encuesta(id, slug, titulo, descripcion, nuevoEstado, formatoExport, creadaEn,
                nuevaPublicadaEn, creadaPor, preguntas);
    }

    public Encuesta conFormatoExport(FormatoExport nuevoFormato) {
        return new Encuesta(id, slug, titulo, descripcion, estado, nuevoFormato, creadaEn, publicadaEn,
                creadaPor, preguntas);
    }

    /** Copia en BORRADOR con ids nuevos (para "editar" una encuesta ya publicada). */
    public Encuesta duplicar(UUID nuevoId, String nuevoSlug, Instant ahora, String autor) {
        List<Pregunta> copias = preguntas.stream().map(p -> p.copiar(UUID.randomUUID())).toList();
        return new Encuesta(nuevoId, nuevoSlug, titulo + " (copia)", descripcion, EstadoEncuesta.BORRADOR,
                formatoExport, ahora, null, autor, copias);
    }

    /**
     * Valida un envío completo. Devuelve los errores por id de pregunta
     * (y bajo la clave "general" los que no son de una pregunta). Vacío = válido.
     */
    public Map<String, List<String>> validar(List<ValorRespuesta> valores) {
        Map<String, List<String>> errores = new LinkedHashMap<>();
        Map<UUID, ValorRespuesta> porPregunta = new HashMap<>();
        for (ValorRespuesta valor : valores == null ? List.<ValorRespuesta>of() : valores) {
            if (valor == null || valor.preguntaId() == null || pregunta(valor.preguntaId()).isEmpty()) {
                agregar(errores, ERROR_GENERAL, "Hay respuestas para preguntas que no son de esta encuesta");
            } else if (porPregunta.put(valor.preguntaId(), valor) != null) {
                agregar(errores, valor.preguntaId().toString(), "La pregunta se respondió más de una vez");
            }
        }
        for (Pregunta pregunta : preguntas) {
            List<String> erroresPregunta = pregunta.validar(porPregunta.get(pregunta.id()));
            for (String error : erroresPregunta) {
                agregar(errores, pregunta.id().toString(), error);
            }
        }
        return errores;
    }

    /** Respuestas normalizadas de un envío ya validado (una por pregunta respondida). */
    public List<Respuesta> normalizar(List<ValorRespuesta> valores) {
        Map<UUID, ValorRespuesta> porPregunta = new HashMap<>();
        for (ValorRespuesta valor : valores) {
            porPregunta.put(valor.preguntaId(), valor);
        }
        List<Respuesta> respuestas = new ArrayList<>();
        for (Pregunta pregunta : preguntas) {
            Respuesta respuesta = pregunta.normalizar(porPregunta.get(pregunta.id()));
            boolean vacia = respuesta.opciones().isEmpty() && respuesta.texto() == null;
            if (!vacia) {
                respuestas.add(respuesta);
            }
        }
        return respuestas;
    }

    /** Errores de la definición (para guardar un borrador o publicar). */
    public List<String> validarDefinicion() {
        List<String> errores = new ArrayList<>();
        if (titulo == null || titulo.isBlank()) {
            errores.add("Falta el título");
        }
        Set<String> codigos = new HashSet<>();
        for (Pregunta pregunta : preguntas) {
            String prefijo = pregunta.codigo() == null || pregunta.codigo().isBlank() ? "Pregunta" : pregunta.codigo();
            if (pregunta.codigo() != null && !codigos.add(pregunta.codigo().strip().toLowerCase())) {
                errores.add(prefijo + ": el código está repetido");
            }
            for (String error : pregunta.validarDefinicion()) {
                errores.add(prefijo + ": " + error);
            }
        }
        return errores;
    }

    private static void agregar(Map<String, List<String>> errores, String clave, String error) {
        List<String> lista = errores.computeIfAbsent(clave, k -> new ArrayList<>());
        if (!lista.contains(error)) {
            lista.add(error);
        }
    }
}
