package org.auth;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.JWTVerifier;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Sesión del admin: después de verificar a Google, emitimos un JWT propio (HS256, 8 horas)
 * que el front manda como "Authorization: Bearer ...". Así no se consulta a Google en cada pedido
 * y no hacen falta cookies entre dominios (Netlify y Render son dominios distintos).
 */
public class ServicioJwt {

    public static final Duration DURACION = Duration.ofHours(8);
    private static final String EMISOR = "encuestas";

    private final Algorithm algoritmo;
    private final JWTVerifier verificador;
    private final Clock reloj;

    public ServicioJwt(String secreto, Clock reloj) {
        this.algoritmo = Algorithm.HMAC256(secreto);
        this.reloj = reloj;
        this.verificador = JWT.require(algoritmo).withIssuer(EMISOR).build();
    }

    public String emitir(String email) {
        Instant ahora = reloj.instant();
        return JWT.create()
                .withIssuer(EMISOR)
                .withSubject(email)
                .withIssuedAt(Date.from(ahora))
                .withExpiresAt(Date.from(vencimiento(ahora)))
                .sign(algoritmo);
    }

    public Instant vencimiento(Instant emitido) {
        return emitido.plus(DURACION);
    }

    /** Email de un token válido y vigente; vacío si no lo es. */
    public Optional<String> email(String token) {
        try {
            return Optional.ofNullable(verificador.verify(token).getSubject());
        } catch (JWTVerificationException e) {
            return Optional.empty();
        }
    }
}
