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
import jakarta.servlet.FilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityFilterTest {
    UsuarioRepository usuarios;
    TokenService tokens;
    SecurityFilter filter;
    Usuario leitor;
    MockHttpServletRequest request;
    MockHttpServletResponse response;
    FilterChain chain;
    
    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        tokens = mock(TokenService.class);
        filter = new SecurityFilter(tokens, usuarios);
        leitor = Fixtures.usuario(1, TipoUsuario.LEITOR);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        chain = mock(FilterChain.class);
        request.addHeader("Authorization", "Bearer teste");
        when(tokens.validarIdentidade("teste")).thenReturn(new TokenService.IdentidadeToken(leitor.getEmail(), 1L));
        when(usuarios.findByEmail(leitor.getEmail())).thenReturn(Optional.of(leitor));
    }
    
    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }
    
    @Test
    void autenticaIdentidadeValida() throws Exception {
        filter.doFilter(request, response, chain);
        assertEquals(leitor.getEmail(), SecurityContextHolder.getContext().getAuthentication().getName());
        verify(chain).doFilter(request, response);
    }
    
    @Test
    void rejeitaUsuarioDesativado() throws Exception {
        leitor.setAtivo(false);
        filter.doFilter(request, response, chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
    
    @Test
    void rejeitaIdentidadeComIdDivergente() throws Exception {
        leitor.setIdUsuario(2L);
        filter.doFilter(request, response, chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
    
    @Test
    void rejeitaUsuarioAnonimizado() throws Exception {
        leitor.setAnonimizadoEm(Fixtures.agora());
        filter.doFilter(request, response, chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
    
    @Test
    void tokenInvalidoNaoAutenticaMasContinuaFiltro() throws Exception {
        when(tokens.validarIdentidade("teste")).thenReturn(null);
        filter.doFilter(request, response, chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }
    
    @Test
    void semBearerNaoConsultaRepositorio() throws Exception {
        request = new MockHttpServletRequest();
        filter.doFilter(request, response, chain);
        verifyNoInteractions(tokens, usuarios);
    }
    
    @Test
    void leitorTemApenasRoleLeitor() {
        assertEquals(List.of("ROLE_LEITOR"), new UsuarioUserDetails(leitor).getAuthorities().stream().map((a)->a.getAuthority()).toList());
    }
    
    @Test
    void adminTemTresRoles() {
        assertEquals(3, new UsuarioUserDetails(Fixtures.usuario(3, TipoUsuario.ADMIN)).getAuthorities().size());
    }
}
