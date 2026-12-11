package br.gov.biblioteca_ag_backend.controller;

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
import br.gov.biblioteca_ag_backend.dto.autenticacao.AutenticacaoDTO;
import br.gov.biblioteca_ag_backend.service.TokenService;
import br.gov.biblioteca_ag_backend.service.AutenticacaoService;
import br.gov.biblioteca_ag_backend.service.LoginRateLimitService;
import org.springframework.mock.web.MockHttpServletRequest;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;

class AuthControllerTest {
    AuthenticationManager manager;
    TokenService tokens;
    UsuarioRepository usuarios;
    RequestValidator validator;
    AuthController controller;
    Usuario leitor;
    MockHttpServletRequest request;
    
    @BeforeEach
    void preparar() {
        manager = mock(AuthenticationManager.class);
        tokens = mock(TokenService.class);
        usuarios = mock(UsuarioRepository.class);
        validator = mock(RequestValidator.class);
        controller = new AuthController(
                new AutenticacaoService(manager, tokens, usuarios),
                new LoginRateLimitService(20, 5, 120, 1000), validator);
        request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.1");
        leitor = Fixtures.usuario(1, TipoUsuario.LEITOR);
    }
    
    void credenciaisValidas() {
        var p = new UsuarioUserDetails(leitor);
        when(manager.authenticate(any(Authentication.class))).thenReturn(new UsernamePasswordAuthenticationToken(p, null, p.getAuthorities()));
        when(usuarios.findById(1L)).thenReturn(Optional.of(leitor));
        when(tokens.gerarToken(any())).thenReturn("token-teste");
    }
    
    @Test
    void loginValidoAtualizaUltimoAcesso() {
        credenciaisValidas();
        var resposta = controller.login(new AutenticacaoDTO(leitor.getEmail(), "senha123"), request);
        assertEquals(200, resposta.getStatusCode().value());
        assertNotNull(resposta.getBody());
        assertNotNull(leitor.getUltimoAcessoEm());
        verify(tokens).gerarToken(any());
    }
    
    @Test
    void senhaInvalidaNaoGeraToken() {
        when(manager.authenticate(any(Authentication.class))).thenThrow(new BadCredentialsException("interno"));
        var erro = assertThrows(BadCredentialsException.class, ()->controller.login(new AutenticacaoDTO(leitor.getEmail(), "errada"), request));
        assertEquals("E-mail ou senha inv\u00e1lidos.", erro.getMessage());
        verifyNoInteractions(tokens);
    }
    
    @Test
    void senhaMultibyteAcimaDoLimiteNaoChegaAoManager() {
        assertThrows(BadCredentialsException.class, ()->controller.login(new AutenticacaoDTO(leitor.getEmail(), "\u00e1".repeat(37)), request));
        verifyNoInteractions(manager, tokens);
    }
    
    @Test
    void contaDesativadaNaoGeraToken() {
        credenciaisValidas();
        leitor.setAtivo(false);
        assertThrows(BadCredentialsException.class, ()->controller.login(new AutenticacaoDTO(leitor.getEmail(), "senha123"), request));
        verifyNoInteractions(tokens);
    }
}
