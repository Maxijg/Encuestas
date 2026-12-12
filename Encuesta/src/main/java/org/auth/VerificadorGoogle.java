package org.auth;

import java.util.Optional;

/**
 * Verifica el ID token que entrega el botón "Iniciar sesión con Google".
 * Es una interfaz para poder reemplazarla en los tests sin hablar con Google.
 */
public interface VerificadorGoogle {

    /** Email verificado del token, o vacío si el token es inválido, vencido o de otra app. */
    Optional<String> emailVerificado(String idToken);
}
