package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.security.UsuarioUserDetails;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Service
public class TokenService {

    private static final String EMISSOR = "auth-api";

    private final Algorithm algorithm;

    private final JWTVerifier verifier;

    private final long expiracaoSegundos;

    public TokenService(

            @Value("${API_SECURITY_TOKEN_SECRET}") String secret,

            @Value("${app.security.jwt.expiracao-segundos:7200}") long expiracaoSegundos

    ) {

        if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 32) {

            throw new IllegalArgumentException("A chave JWT deve possuir pelo menos 32 bytes.");
        }

        if (expiracaoSegundos <= 0) {

            throw new IllegalArgumentException("O prazo de expiração JWT deve ser positivo.");
        }

        this.algorithm = Algorithm.HMAC256(secret);

        this.verifier = JWT.require(algorithm).withIssuer(EMISSOR).build();

        this.expiracaoSegundos = expiracaoSegundos;
    }

    public String gerarToken(UsuarioUserDetails usuario) {

        try {

            Instant agora = Instant.now();

            return JWT.create()

                    .withIssuer(EMISSOR)

                    .withSubject(usuario.getUsername())

                    .withClaim("idUsuario", usuario.getUsuario().getIdUsuario())

                    .withIssuedAt(agora)

                    .withExpiresAt(agora.plusSeconds(expiracaoSegundos))

                    .sign(algorithm);

        } catch (JWTCreationException exception) {

            throw new IllegalStateException("Erro ao gerar token JWT.", exception);
        }
    }

    public IdentidadeToken validarIdentidade(String token) {

        if (token == null || token.isBlank()) {
            return null;
        }

        try {

            DecodedJWT decodedJWT = verifier.verify(token);

            String email = decodedJWT.getSubject();

            Long idUsuario = decodedJWT.getClaim("idUsuario").asLong();

            if (email == null || email.isBlank() || idUsuario == null || idUsuario <= 0 || decodedJWT.getExpiresAt() == null) {

                return null;
            }

            return new IdentidadeToken(email, idUsuario);

        } catch (JWTVerificationException exception) {

            return null;
        }
    }

    public String validateToken(String token) {

        IdentidadeToken identidade = validarIdentidade(token);

        return identidade != null ? identidade.email() : "";
    }

    public record IdentidadeToken(String email, Long idUsuario) {
    }
}