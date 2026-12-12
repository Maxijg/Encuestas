package org.modelo;

import org.modelo.reglas.ReglasPregunta;
import org.modelo.reglas.ValidadorFormato;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pregunta abierta (texto libre, con reglas de formato opcionales).
 * Es la raíz de la jerarquía: las preguntas de opciones extienden de acá.
 * Las preguntas son definiciones inmutables: no guardan la respuesta de nadie,
 * solo saben validar y normalizar lo que se les responde.
 */
public class Pregunta {

    public static final String TIPO = "Abierta";

    protected final UUID id;
    protected final String codigo;
    protected final String enunciado;
    protected final boolean obligatoria;
    protected final ReglasPregunta reglas;

    public Pregunta(UUID id, String codigo, String enunciado, boolean obligatoria, ReglasPregunta reglas) {
        this.id = id;
        this.codigo = codigo;
        this.enunciado = enunciado;
        this.obligatoria = obligatoria;
        this.reglas = ReglasPregunta.oNinguna(reglas);
    }

    public String tipo() {
        return TIPO;
    }

    public UUID id() {
        return id;
    }

    public String codigo() {
        return codigo;
    }

    public String enunciado() {
        return enunciado;
    }

    public boolean obligatoria() {
        return obligatoria;
    }

    public ReglasPregunta reglas() {
        return reglas;
    }

    public List<Opcion> opciones() {
        return List.of();
    }

    /** Copia de la definición con otro id (para duplicar encuestas). */
    public Pregunta copiar(UUID nuevoId) {
        return new Pregunta(nuevoId, codigo, enunciado, obligatoria, reglas);
    }

    /** Errores de lo respondido. valor puede ser null (pregunta sin responder). */
    public List<String> validar(ValorRespuesta valor) {
        String texto = valor == null ? "" : valor.textoLimpio();
        if (texto.isEmpty()) {
            return obligatoria ? List.of("Esta pregunta es obligatoria") : List.of();
        }
        return ValidadorFormato.validar(texto, reglas);
    }

    /** Respuesta lista para guardar. Asume que validar() no devolvió errores. */
    public Respuesta normalizar(ValorRespuesta valor) {
        String texto = valor == null ? "" : valor.textoLimpio();
        if (texto.isEmpty()) {
            return new Respuesta(id, List.of(), null, null);
        }
        return new Respuesta(id, List.of(), texto, ValidadorFormato.numero(texto, reglas).orElse(null));
    }

    /** Errores en la definición hecha por el admin. */
    public List<String> validarDefinicion() {
        List<String> errores = new ArrayList<>();
        if (codigo == null || codigo.isBlank()) {
            errores.add("Falta el código de la pregunta");
        }
        if (enunciado == null || enunciado.isBlank()) {
            errores.add("Falta el enunciado");
        }
        errores.addAll(ValidadorFormato.validarDefinicion(reglas));
        return errores;
    }

    @Override
    public String toString() {
        return codigo + " " + enunciado;
    }
}
