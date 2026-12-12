import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.modelo.Encuesta;
import org.modelo.Envio;
import org.modelo.EstadoEncuesta;
import org.modelo.FormatoExport;
import org.modelo.Respuesta;
import org.serializadores.ExportadorCSV;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.UUID;

/** Formato del CSV: columnas por pregunta, códigos/textos, columna _otro y escape. */
public class TestExportadorCSV {

    private static String exportar(Encuesta encuesta, List<Envio> envios) {
        StringBuilder salida = new StringBuilder();
        ExportadorCSV exportador = new ExportadorCSV(encuesta, salida);
        envios.forEach(exportador::escribir);
        exportador.terminar();
        return salida.toString();
    }

    private static List<CSVRecord> leer(String csv) throws IOException {
        Assertions.assertEquals('\uFEFF', csv.charAt(0), "Tiene que empezar con BOM para Excel");
        try (CSVParser parser = CSVFormat.DEFAULT.parse(new StringReader(csv.substring(1)))) {
            return parser.getRecords();
        }
    }

    private static Envio envioCompleto(Encuesta encuesta) {
        return new Envio(UUID.randomUUID(), encuesta.id(), UUID.randomUUID(), Fixtures.AHORA, encuesta.normalizar(
                List.of(new org.modelo.ValorRespuesta(Fixtures.P_SEXO, List.of(1), null),
                        new org.modelo.ValorRespuesta(Fixtures.P_EDAD, null, "30"),
                        new org.modelo.ValorRespuesta(Fixtures.P_IDEOLOGIA, List.of(5), "Libertario, \"liberal\""),
                        new org.modelo.ValorRespuesta(Fixtures.P_REDES, List.of(2, 5), "Mastodon"),
                        new org.modelo.ValorRespuesta(Fixtures.P_COLORES, List.of(2), null))));
    }

    @Test
    void formatoCodigo() throws IOException {
        Encuesta encuesta = Fixtures.encuesta(EstadoEncuesta.PUBLICADA, FormatoExport.CODIGO);
        List<CSVRecord> filas = leer(exportar(encuesta, List.of(envioCompleto(encuesta))));

        Assertions.assertEquals(List.of("envio_id", "enviado_en", "P1", "P2", "P5", "P5_otro", "P6", "P6_otro", "P7"),
                filas.get(0).toList());
        List<String> fila = filas.get(1).toList();
        Assertions.assertEquals("2026-12-12T12:00-03:00", fila.get(1), "Fecha en hora argentina");
        Assertions.assertEquals(List.of("1", "30", "5", "Libertario, \"liberal\"", "2|5", "Mastodon", "2"),
                fila.subList(2, fila.size()));
    }

    @Test
    void formatoTexto() throws IOException {
        Encuesta encuesta = Fixtures.encuesta(EstadoEncuesta.PUBLICADA, FormatoExport.TEXTO);
        List<String> fila = leer(exportar(encuesta, List.of(envioCompleto(encuesta)))).get(1).toList();
        Assertions.assertEquals(List.of("Masculino", "30", "Otro", "Libertario, \"liberal\"", "Instagram|Otra",
                "Mastodon", "Azul, claro"), fila.subList(2, fila.size()));
    }

    @Test
    void formatoAmbos() throws IOException {
        Encuesta encuesta = Fixtures.encuesta(EstadoEncuesta.PUBLICADA, FormatoExport.AMBOS);
        List<CSVRecord> filas = leer(exportar(encuesta, List.of(envioCompleto(encuesta))));
        Assertions.assertEquals(List.of("envio_id", "enviado_en", "P1_cod", "P1_texto", "P2", "P5_cod", "P5_texto",
                "P5_otro", "P6_cod", "P6_texto", "P6_otro", "P7_cod", "P7_texto"), filas.get(0).toList());
        List<String> fila = filas.get(1).toList();
        Assertions.assertEquals(List.of("1", "Masculino", "30"), fila.subList(2, 5));
    }

    @Test
    void preguntasSinResponderQuedanVacias() throws IOException {
        Encuesta encuesta = Fixtures.publicada();
        Envio vacio = new Envio(UUID.randomUUID(), encuesta.id(), UUID.randomUUID(), Fixtures.AHORA,
                List.<Respuesta>of());
        List<String> fila = leer(exportar(encuesta, List.of(vacio))).get(1).toList();
        Assertions.assertTrue(fila.subList(2, fila.size()).stream().allMatch(String::isEmpty));
    }

    @Test
    void sinEnviosSoloEncabezado() throws IOException {
        Assertions.assertEquals(1, leer(exportar(Fixtures.publicada(), List.of())).size());
    }

    @Test
    void textosLibresNoSeInterpretanComoFormulas() throws IOException {
        Encuesta encuesta = Fixtures.encuesta(EstadoEncuesta.PUBLICADA, FormatoExport.CODIGO);
        Envio envio = new Envio(UUID.randomUUID(), encuesta.id(), UUID.randomUUID(), Fixtures.AHORA, encuesta.normalizar(
                List.of(new org.modelo.ValorRespuesta(Fixtures.P_SEXO, List.of(1), null),
                        new org.modelo.ValorRespuesta(Fixtures.P_EDAD, null, "30"),
                        new org.modelo.ValorRespuesta(Fixtures.P_IDEOLOGIA, List.of(5), "=HYPERLINK(\"http://x\")"),
                        new org.modelo.ValorRespuesta(Fixtures.P_REDES, List.of(5), "@SUM(A1)"),
                        new org.modelo.ValorRespuesta(Fixtures.P_COLORES, List.of(2), null))));
        List<String> fila = leer(exportar(encuesta, List.of(envio))).get(1).toList();

        Assertions.assertEquals("'=HYPERLINK(\"http://x\")", fila.get(5));
        Assertions.assertEquals("'@SUM(A1)", fila.get(7));
    }

    @Test
    void celdaSeguraDejaNumerosYTextoComun() {
        Assertions.assertEquals("-5", ExportadorCSV.celdaSegura("-5"));
        Assertions.assertEquals("+3,5", ExportadorCSV.celdaSegura("+3,5"));
        Assertions.assertEquals("Bluesky", ExportadorCSV.celdaSegura("Bluesky"));
        Assertions.assertEquals("", ExportadorCSV.celdaSegura(null));
        Assertions.assertEquals("'-1+1", ExportadorCSV.celdaSegura("-1+1"));
        Assertions.assertEquals("'+54 11 1234", ExportadorCSV.celdaSegura("+54 11 1234"));
        Assertions.assertEquals("'\tx", ExportadorCSV.celdaSegura("\tx"));
    }
}
