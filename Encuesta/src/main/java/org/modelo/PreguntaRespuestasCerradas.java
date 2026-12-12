package org.modelo;

import org.modelo.reglas.ReglasPregunta;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Pregunta cerrada: se elige exactamente una opción. */
public class PreguntaRespuestasCerradas extends Pregunta {

    public static final String TIPO = "Cerrada";

    protected final List<Opcion> opciones;

    public PreguntaRespuestasCerradas(UUID id, String codigo, String enunciado, boolean obligatoria,
                                      List<Opcion> opciones, ReglasPregunta reglas) {
        super(id, codigo, enunciado, obligatoria, reglas);
        this.opciones = List.copyOf(opciones == null ? List.of() : opciones);
    }

    @Override
    public String tipo() {
        return TIPO;
    }

    @Override
    public List<Opcion> opciones() {
        return opciones;
    }

    @Override
    public PreguntaRespuestasCerradas copiar(UUID nuevoId) {
        return new PreguntaRespuestasCerradas(nuevoId, codigo, enunciado, obligatoria, opciones, reglas);
    }

    /** ¿Se pueden elegir varias opciones? */
    protected boolean permiteVarias() {
        return false;
    }

    /** ¿Puede tener opciones que abren texto ("Otro: ¿Cuál?")? */
    protected boolean permiteTextoLibre() {
        return false;
    }

    public Optional<Opcion> opcionConCodigo(int codigo) {
        return opciones.stream().filter(o -> o.codigo() == codigo).findFirst();
    }

    public boolean tieneOpcionQueAbreTexto() {
        return opciones.stream().anyMatch(Opcion::abreTexto);
    }

    @Override
    public List<String> validar(ValorRespuesta valor) {
        List<Integer> elegidas = valor == null ? List.of() : valor.opcionesONada();
        if (elegidas.isEmpty()) {
            return obligatoria ? List.of(permiteVarias() ? "Elegí al menos una opción" : "Elegí una opción") : List.of();
        }

        List<String> errores = new ArrayList<>();
        if (!permiteVarias() && elegidas.size() > 1) {
            errores.add("Elegí una sola opción");
        }
        if (new HashSet<>(elegidas).size() != elegidas.size()) {
            errores.add("Hay opciones repetidas");
        }
        boolean abreTexto = false;
        for (Integer codigoElegido : elegidas) {
            Optional<Opcion> opcion = codigoElegido == null ? Optional.empty() : opcionConCodigo(codigoElegido);
            if (opcion.isEmpty()) {
                errores.add("La opción " + codigoElegido + " no existe");
            } else if (opcion.get().abreTexto()) {
                abreTexto = true;
            }
        }
        if (permiteVarias()) {
            if (reglas.minSelecciones() != null && elegidas.size() < reglas.minSelecciones()) {
                errores.add("Elegí al menos " + reglas.minSelecciones() + " opciones");
            }
            if (reglas.maxSelecciones() != null && elegidas.size() > reglas.maxSelecciones()) {
                errores.add("Elegí como máximo " + reglas.maxSelecciones() + " opciones");
            }
        }
        if (abreTexto) {
            String texto = valor.textoLimpio();
            if (texto.isEmpty()) {
                errores.add("Completá el campo ¿Cuál?");
            } else if (texto.length() > reglas.maxLargoOtroEfectivo()) {
                errores.add("¿Cuál? debe tener como máximo " + reglas.maxLargoOtroEfectivo() + " caracteres");
            }
        }
        return errores;
    }

    @Override
    public Respuesta normalizar(ValorRespuesta valor) {
        List<Integer> elegidas = valor == null ? List.of() : valor.opcionesONada();
        // Se guardan en el orden en que figuran las opciones, no en el que se hizo click.
        List<Integer> ordenadas = opciones.stream()
                .map(Opcion::codigo)
                .filter(elegidas::contains)
                .toList();
        boolean abreTexto = ordenadas.stream()
                .map(this::opcionConCodigo)
                .anyMatch(o -> o.isPresent() && o.get().abreTexto());
        String texto = abreTexto ? valor.textoLimpio() : null;
        return new Respuesta(id, ordenadas, texto, null);
    }

    @Override
    public List<String> validarDefinicion() {
        List<String> errores = new ArrayList<>();
        if (codigo == null || codigo.isBlank()) {
            errores.add("Falta el código de la pregunta");
        }
        if (enunciado == null || enunciado.isBlank()) {
            errores.add("Falta el enunciado");
        }
        if (opciones.size() < 2) {
            errores.add("Tiene que tener al menos 2 opciones");
        }
        Set<Integer> codigos = new HashSet<>();
        for (Opcion opcion : opciones) {
            if (!codigos.add(opcion.codigo())) {
                errores.add("El código de opción " + opcion.codigo() + " está repetido");
            }
            if (opcion.texto() == null || opcion.texto().isBlank()) {
                errores.add("La opción " + opcion.codigo() + " no tiene texto");
            }
            if (opcion.abreTexto() && !permiteTextoLibre()) {
                errores.add("Solo las preguntas Semi-cerrada y Semi-múltiple pueden tener opciones que abren texto");
            }
        }
        if (reglas.minSelecciones() != null && reglas.maxSelecciones() != null
                && reglas.minSelecciones() > reglas.maxSelecciones()) {
            errores.add("El mínimo de selecciones no puede ser mayor que el máximo");
        }
        if (reglas.maxSelecciones() != null && reglas.maxSelecciones() > opciones.size()) {
            errores.add("El máximo de selecciones no puede superar la cantidad de opciones");
        }
        return errores;
    }
}
