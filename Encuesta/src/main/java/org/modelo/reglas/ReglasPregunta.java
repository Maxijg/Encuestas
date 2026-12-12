package org.modelo.reglas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * Reglas configurables por pregunta. Todas son opcionales (null = sin restricción).
 * formato: texto | entero | decimal | email | regex (solo abiertas).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReglasPregunta(
        String formato,
        BigDecimal min,
        BigDecimal max,
        Integer minLargo,
        Integer maxLargo,
        String patron,
        String mensajeError,
        Integer minSelecciones,
        Integer maxSelecciones,
        Integer maxLargoOtro
) {
    public static final ReglasPregunta NINGUNA =
            new ReglasPregunta(null, null, null, null, null, null, null, null, null, null);

    public static final int MAX_LARGO_TEXTO_POR_DEFECTO = 2000;
    public static final int MAX_LARGO_OTRO_POR_DEFECTO = 200;

    public static ReglasPregunta oNinguna(ReglasPregunta reglas) {
        return reglas == null ? NINGUNA : reglas;
    }

    public String formatoONulo() {
        return formato == null || formato.isBlank() ? "texto" : formato;
    }

    public int maxLargoEfectivo() {
        return maxLargo == null ? MAX_LARGO_TEXTO_POR_DEFECTO : maxLargo;
    }

    public int maxLargoOtroEfectivo() {
        return maxLargoOtro == null ? MAX_LARGO_OTRO_POR_DEFECTO : maxLargoOtro;
    }
}
