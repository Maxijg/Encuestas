package org.servicio;

/**
 * Errores que la API traduce a un código HTTP (ver EncuestaServer):
 * NoEncontrada → 404, Conflicto → 409, DatosInvalidos → 400.
 */
public abstract class ErrorDeNegocio extends RuntimeException {

    protected ErrorDeNegocio(String mensaje) {
        super(mensaje);
    }

    public static final class NoEncontrada extends ErrorDeNegocio {
        public NoEncontrada(String mensaje) {
            super(mensaje);
        }
    }

    public static final class Conflicto extends ErrorDeNegocio {
        public Conflicto(String mensaje) {
            super(mensaje);
        }
    }

    /** errores: lista de textos (definición) o mapa idPregunta → textos (envío). */
    public static final class DatosInvalidos extends ErrorDeNegocio {
        private final transient Object errores;

        public DatosInvalidos(String mensaje, Object errores) {
            super(mensaje);
            this.errores = errores;
        }

        public Object errores() {
            return errores;
        }
    }
}
