package org.modelo.reglas;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Valida el texto de una respuesta abierta contra sus reglas. */
public final class ValidadorFormato {

    public static final Set<String> FORMATOS = Set.of("texto", "entero", "decimal", "email", "regex");

    private static final Pattern ENTERO = Pattern.compile("-?\\d+");
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+([.,]\\d+)?");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private ValidadorFormato() {
    }

    /** Devuelve los errores (vacío si es válido). El texto no debe estar vacío. */
    public static List<String> validar(String texto, ReglasPregunta reglas) {
        List<String> errores = new ArrayList<>();
        String formato = reglas.formatoONulo();

        if (reglas.minLargo() != null && texto.length() < reglas.minLargo()) {
            errores.add("Debe tener al menos " + reglas.minLargo() + " caracteres");
        }
        if (texto.length() > reglas.maxLargoEfectivo()) {
            errores.add("Debe tener como máximo " + reglas.maxLargoEfectivo() + " caracteres");
        }

        switch (formato) {
            case "entero" -> {
                if (!ENTERO.matcher(texto).matches()) {
                    errores.add("Ingresá un número entero, sin puntos ni letras");
                } else {
                    validarRango(new BigDecimal(texto), reglas, errores);
                }
            }
            case "decimal" -> {
                if (!DECIMAL.matcher(texto).matches()) {
                    errores.add("Ingresá un número");
                } else {
                    validarRango(new BigDecimal(texto.replace(',', '.')), reglas, errores);
                }
            }
            case "email" -> {
                if (!EMAIL.matcher(texto).matches()) {
                    errores.add("Ingresá un email válido");
                }
            }
            case "regex" -> {
                if (reglas.patron() != null && !Pattern.compile(reglas.patron()).matcher(texto).matches()) {
                    errores.add("El formato no es válido");
                }
            }
            default -> {
                // texto libre: solo largos
            }
        }

        if (!errores.isEmpty() && reglas.mensajeError() != null && !reglas.mensajeError().isBlank()) {
            return List.of(reglas.mensajeError());
        }
        return errores;
    }

    /** Valor numérico normalizado si el formato es numérico y el texto es válido. */
    public static Optional<BigDecimal> numero(String texto, ReglasPregunta reglas) {
        String formato = reglas.formatoONulo();
        if (formato.equals("entero") && ENTERO.matcher(texto).matches()) {
            return Optional.of(new BigDecimal(texto));
        }
        if (formato.equals("decimal") && DECIMAL.matcher(texto).matches()) {
            return Optional.of(new BigDecimal(texto.replace(',', '.')));
        }
        return Optional.empty();
    }

    /** Errores en la definición de las reglas (las arma el admin). */
    public static List<String> validarDefinicion(ReglasPregunta reglas) {
        List<String> errores = new ArrayList<>();
        String formato = reglas.formatoONulo();
        if (!FORMATOS.contains(formato)) {
            errores.add("Formato desconocido: " + formato);
        }
        if (formato.equals("regex")) {
            if (reglas.patron() == null || reglas.patron().isBlank()) {
                errores.add("El formato regex necesita un patrón");
            } else {
                try {
                    Pattern.compile(reglas.patron());
                } catch (PatternSyntaxException e) {
                    errores.add("El patrón no es una expresión regular válida");
                }
            }
        }
        if (reglas.min() != null && reglas.max() != null && reglas.min().compareTo(reglas.max()) > 0) {
            errores.add("El mínimo no puede ser mayor que el máximo");
        }
        if (reglas.minLargo() != null && reglas.maxLargo() != null && reglas.minLargo() > reglas.maxLargo()) {
            errores.add("El largo mínimo no puede ser mayor que el máximo");
        }
        return errores;
    }

    private static void validarRango(BigDecimal valor, ReglasPregunta reglas, List<String> errores) {
        if (reglas.min() != null && valor.compareTo(reglas.min()) < 0) {
            errores.add("Debe ser mayor o igual a " + reglas.min().toPlainString());
        }
        if (reglas.max() != null && valor.compareTo(reglas.max()) > 0) {
            errores.add("Debe ser menor o igual a " + reglas.max().toPlainString());
        }
    }
}
