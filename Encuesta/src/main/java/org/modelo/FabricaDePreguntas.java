package org.modelo;

import org.modelo.reglas.ReglasPregunta;

import java.util.List;
import java.util.UUID;

/** Crea la subclase de Pregunta que corresponde a un tipo ("Abierta", "Cerrada", ...). */
public final class FabricaDePreguntas {

    public static final List<String> TIPOS = List.of(
            Pregunta.TIPO,
            PreguntaRespuestasCerradas.TIPO,
            PreguntaSemiCerradaSemiAbierta.TIPO,
            PreguntaRespuestaMultiple.TIPO,
            PreguntaSemiMultiple.TIPO);

    private FabricaDePreguntas() {
    }

    public static Pregunta crear(String tipo, UUID id, String codigo, String enunciado, boolean obligatoria,
                                 List<Opcion> opciones, ReglasPregunta reglas) {
        if (tipo == null) {
            throw new IllegalArgumentException("Falta el tipo de pregunta");
        }
        return switch (tipo) {
            case Pregunta.TIPO -> new Pregunta(id, codigo, enunciado, obligatoria, reglas);
            case PreguntaRespuestasCerradas.TIPO ->
                    new PreguntaRespuestasCerradas(id, codigo, enunciado, obligatoria, opciones, reglas);
            case PreguntaSemiCerradaSemiAbierta.TIPO ->
                    new PreguntaSemiCerradaSemiAbierta(id, codigo, enunciado, obligatoria, opciones, reglas);
            case PreguntaRespuestaMultiple.TIPO ->
                    new PreguntaRespuestaMultiple(id, codigo, enunciado, obligatoria, opciones, reglas);
            case PreguntaSemiMultiple.TIPO ->
                    new PreguntaSemiMultiple(id, codigo, enunciado, obligatoria, opciones, reglas);
            default -> throw new IllegalArgumentException("Tipo de pregunta desconocido: " + tipo);
        };
    }
}
