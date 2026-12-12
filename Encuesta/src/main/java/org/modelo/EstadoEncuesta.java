package org.modelo;

public enum EstadoEncuesta {
    BORRADOR, PUBLICADA, CERRADA;

    public boolean sePuedePublicar() {
        return this == BORRADOR || this == CERRADA;
    }

    public boolean sePuedeCerrar() {
        return this == PUBLICADA;
    }

    public boolean sePuedeEditar() {
        return this == BORRADOR;
    }
}
