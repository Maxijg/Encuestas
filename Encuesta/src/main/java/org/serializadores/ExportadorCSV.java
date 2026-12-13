package org.serializadores;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.modelo.Encuesta;
import org.modelo.Envio;
import org.modelo.FormatoExport;
import org.modelo.Opcion;
import org.modelo.Pregunta;
import org.modelo.PreguntaRespuestasCerradas;
import org.modelo.Respuesta;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Escribe los envíos de una encuesta en CSV "ancho": una fila por envío (persona) y una
 * columna por pregunta, con el código de la pregunta como encabezado (P1, P2...), igual que
 * la planilla del negocio.
 *
 * <p>Preguntas de opciones según {@link FormatoExport}:
 * CODIGO → "P1" con el código; TEXTO → "P1" con el texto; AMBOS → "P1_cod" y "P1_texto".
 * Si alguna opción abre texto, se agrega "P5_otro" con lo escrito en "¿Cuál?".
 * Selecciones múltiples se unen con "|".
 *
 * <p>Empieza con BOM UTF-8 para que Excel muestre bien los acentos. El escape de comas,
 * comillas y saltos de línea lo hace Commons CSV.
 *
 * <p>Todo texto que viene del usuario pasa por {@link #celdaSegura(String)} para evitar
 * inyección de fórmulas en Excel/Sheets (ver ADR 019).
 */
public class ExportadorCSV {

    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    public static final String SEPARADOR_MULTIPLE = "|";

    private final Encuesta encuesta;
    private final CSVPrinter impresora;

    public ExportadorCSV(Encuesta encuesta, Appendable salida) {
        this.encuesta = encuesta;
        try {
            salida.append('\uFEFF');
            this.impresora = new CSVPrinter(salida, CSVFormat.DEFAULT);
            impresora.printRecord(encabezados());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<String> encabezados() {
        List<String> columnas = new ArrayList<>(List.of());//new ArrayList<>(List.of("envio_id", "enviado_en"));
        for (Pregunta pregunta : encuesta.preguntas()) {
            String codigo = pregunta.codigo();
            String enunciado = pregunta.enunciado();
            if (pregunta.opciones().isEmpty()) {
                columnas.add(enunciado);
                continue;
            }
            if (encuesta.formatoExport() == FormatoExport.AMBOS) {
                columnas.add(codigo + "_cod");
                columnas.add(enunciado + "_texto");
            } else {
                columnas.add(codigo);
            }
            if (abreTexto(pregunta)) {
                columnas.add(codigo + "_otro");
            }
        }
        return columnas;
    }

    public void escribir(Envio envio) {
        Map<UUID, Respuesta> porPregunta = new HashMap<>();
        for (Respuesta respuesta : envio.respuestas()) {
            porPregunta.put(respuesta.preguntaId(), respuesta);
        }
        List<String> fila = new ArrayList<>();
        //fila.add(envio.id().toString());
        //fila.add(envio.enviadoEn().atZone(ZONA).toOffsetDateTime().toString());
        for (Pregunta pregunta : encuesta.preguntas()) {
            Respuesta respuesta = porPregunta.get(pregunta.id());
            if (pregunta.opciones().isEmpty()) {
                fila.add(celdaSegura(respuesta == null ? null : respuesta.texto()));
                continue;
            }
            List<Integer> elegidas = respuesta == null ? List.of() : respuesta.opciones();
            String codigos = elegidas.stream().map(String::valueOf).collect(Collectors.joining(SEPARADOR_MULTIPLE));
            String textos = celdaSegura(elegidas.stream().map(c -> textoDeOpcion(pregunta, c))
                    .collect(Collectors.joining(SEPARADOR_MULTIPLE)));
            switch (encuesta.formatoExport()) {
                case CODIGO -> fila.add(codigos);
                case TEXTO -> fila.add(textos);
                case AMBOS -> {
                    fila.add(codigos);
                    fila.add(textos);
                }
            }
            if (abreTexto(pregunta)) {
                fila.add(celdaSegura(respuesta == null ? null : respuesta.texto()));
            }
        }
        try {
            impresora.printRecord(fila);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void terminar() {
        try {
            impresora.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Un número tal cual (entero o decimal, con signo opcional); se deja sin tocar. */
    private static final java.util.regex.Pattern NUMERO = java.util.regex.Pattern.compile("[+-]?\\d+([.,]\\d+)?");

    /**
     * Neutraliza la inyección de fórmulas (CSV injection): si el texto empieza con un
     * carácter que Excel, LibreOffice o Google Sheets interpretan como inicio de fórmula
     * ({@code = + - @}, tabulación o retorno de carro), le antepone un apóstrofo para que se
     * muestre como texto. Los números con signo ({@code -5}, {@code +3,5}) no se tocan, para
     * que sigan siendo números en la planilla.
     *
     * @param valor texto escrito por quien respondió (o texto de opción); puede ser null
     * @return el valor listo para la celda; "" si era null
     */
    public static String celdaSegura(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        char primero = valor.charAt(0);
        boolean peligroso = primero == '=' || primero == '+' || primero == '-' || primero == '@'
                || primero == '\t' || primero == '\r';
        if (peligroso && !NUMERO.matcher(valor).matches()) {
            return "'" + valor;
        }
        return valor;
    }

    private static boolean abreTexto(Pregunta pregunta) {
        return pregunta instanceof PreguntaRespuestasCerradas cerrada && cerrada.tieneOpcionQueAbreTexto();
    }

    private static String textoDeOpcion(Pregunta pregunta, int codigo) {
        return pregunta.opciones().stream()
                .filter(o -> o.codigo() == codigo)
                .map(Opcion::texto)
                .findFirst()
                .orElse(String.valueOf(codigo));
    }
}
