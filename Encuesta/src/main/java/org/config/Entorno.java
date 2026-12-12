package org.config;

public enum Entorno {
    DEV, PREVIEW, PROD;

    public static Entorno desde(String valor) {
        if (valor == null || valor.isBlank()) {
            return DEV;
        }
        return switch (valor.strip().toLowerCase()) {
            case "dev", "local", "development" -> DEV;
            case "preview", "staging" -> PREVIEW;
            case "prod", "production" -> PROD;
            default -> throw new IllegalArgumentException("ENV desconocido: " + valor + " (usar dev, preview o prod)");
        };
    }
}
