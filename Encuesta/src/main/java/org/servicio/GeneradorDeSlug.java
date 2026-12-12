package org.servicio;

import java.security.SecureRandom;

/**
 * Slugs para los links públicos (/e/&lt;slug&gt;). 10 caracteres de un alfabeto de 32 → ~10^15
 * combinaciones: imposible de adivinar por fuerza bruta. Se sacan caracteres ambiguos (0/o, 1/l).
 */
public final class GeneradorDeSlug {

    private static final String ALFABETO = "abcdefghijkmnpqrstuvwxyz23456789";
    private static final int LARGO = 10;
    private static final SecureRandom AZAR = new SecureRandom();

    private GeneradorDeSlug() {
    }

    public static String nuevo() {
        StringBuilder slug = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) {
            slug.append(ALFABETO.charAt(AZAR.nextInt(ALFABETO.length())));
        }
        return slug.toString();
    }
}
