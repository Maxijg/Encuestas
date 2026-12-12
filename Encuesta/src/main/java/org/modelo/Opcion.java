package org.modelo;

/**
 * Una opción de una pregunta cerrada. El código es el que figura en la planilla del negocio
 * (1 = Masculino, 2 = Femenino...). Si abreTexto es true, al elegirla se pide un "¿Cuál?".
 */
public record Opcion(int codigo, String texto, boolean abreTexto) {
}
