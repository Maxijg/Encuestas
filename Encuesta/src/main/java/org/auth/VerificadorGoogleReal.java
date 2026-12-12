package org.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * Verificación real con la librería oficial de Google: valida firma (claves públicas de Google,
 * que la librería cachea), vencimiento, emisor y que la audiencia sea nuestro GOOGLE_CLIENT_ID.
 */
public class VerificadorGoogleReal implements VerificadorGoogle {

    private static final Logger LOG = LoggerFactory.getLogger(VerificadorGoogleReal.class);

    private final GoogleIdTokenVerifier verificador;

    public VerificadorGoogleReal(String clientId) {
        this.verificador = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(List.of(clientId))
                .build();
    }

    @Override
    public Optional<String> emailVerificado(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            return Optional.empty();
        }
        try {
            GoogleIdToken token = verificador.verify(idToken);
            if (token == null || !Boolean.TRUE.equals(token.getPayload().getEmailVerified())) {
                return Optional.empty();
            }
            return Optional.ofNullable(token.getPayload().getEmail());
        } catch (Exception e) {
            LOG.warn("No se pudo verificar el token de Google: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
