package org.modelo;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * La respuesta ya validada y normalizada de una pregunta, tal como se guarda.
 * opciones: códigos elegidos (vacía en abiertas). texto: respuesta abierta o "¿Cuál?".
 * numero: valor numérico de una abierta con formato entero/decimal.
 */
public record Respuesta(UUID preguntaId, List<Integer> opciones, String texto, BigDecimal numero) {
}
