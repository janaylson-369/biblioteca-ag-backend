package br.gov.biblioteca_ag_backend.security;

import br.gov.biblioteca_ag_backend.model.*;
import br.gov.biblioteca_ag_backend.enums.*;
import br.gov.biblioteca_ag_backend.exceptions.*;
import br.gov.biblioteca_ag_backend.repository.*;
import br.gov.biblioteca_ag_backend.security.UsuarioUserDetails;
import br.gov.biblioteca_ag_backend.support.Fixtures;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.data.domain.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import br.gov.biblioteca_ag_backend.service.TokenService;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

class TokenServiceTest {
    static final String SECRET = "chave-ficticia-de-teste-com-mais-de-32-bytes";
    TokenService service = new TokenService(SECRET, 7200);
    
    @Test
    void geraEValidaIdentidade() {
        Usuario u = Fixtures.usuario(7, TipoUsuario.LEITOR);
        var id = service.validarIdentidade(service.gerarToken(new UsuarioUserDetails(u)));
        assertNotNull(id);
        assertEquals(7L, id.idUsuario());
        assertEquals(u.getEmail(), id.email());
    }
    
    @Test
    void rejeitaAssinaturaDeOutraChave() {
        String token = new TokenService(SECRET + "-outra", 7200).gerarToken(new UsuarioUserDetails(Fixtures.usuario(7, TipoUsuario.LEITOR)));
        assertNull(service.validarIdentidade(token));
    }
    
    @Test
    void rejeitaExpirado() {
        String token = JWT.create().withIssuer("auth-api").withSubject("teste@example.test").withClaim("idUsuario", 7L).withExpiresAt(Instant.now().minusSeconds(60)).sign(Algorithm.HMAC256(SECRET));
        assertNull(service.validarIdentidade(token));
    }
    
    @Test
    void rejeitaSemExpiracao() {
        String token = JWT.create().withIssuer("auth-api").withSubject("teste@example.test").withClaim("idUsuario", 7L).sign(Algorithm.HMAC256(SECRET));
        assertNull(service.validarIdentidade(token));
    }
    
    @Test
    void rejeitaSemId() {
        String token = JWT.create().withIssuer("auth-api").withSubject("teste@example.test").withExpiresAt(Instant.now().plusSeconds(600)).sign(Algorithm.HMAC256(SECRET));
        assertNull(service.validarIdentidade(token));
    }
    
    @Test
    void rejeitaEmissorIncorreto() {
        String token = JWT.create().withIssuer("outro").withSubject("teste@example.test").withClaim("idUsuario", 7L).withExpiresAt(Instant.now().plusSeconds(600)).sign(Algorithm.HMAC256(SECRET));
        assertNull(service.validarIdentidade(token));
    }
    
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "invalido", "a.b.c"})
    void rejeitaTokenInvalido(String token) {
        assertNull(service.validarIdentidade(token));
        assertEquals("", service.validateToken(token));
    }
    
    @Test
    void rejeitaChaveCurta() {
        assertThrows(IllegalArgumentException.class, ()->new TokenService("curta", 7200));
    }
    
    @Test
    void rejeitaPrazoNaoPositivo() {
        assertThrows(IllegalArgumentException.class, ()->new TokenService(SECRET, 0));
    }
}
