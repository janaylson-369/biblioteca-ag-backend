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
import br.gov.biblioteca_ag_backend.controller.CategoriaController;
import br.gov.biblioteca_ag_backend.dto.categoria.*;
import br.gov.biblioteca_ag_backend.service.*;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Contexto MVC e Spring Security reais, sem Spring Boot, JPA ou Supabase. 
 */
@SpringJUnitConfig(SecurityHttpTest.Config.class)
@WebAppConfiguration
class SecurityHttpTest {
    
    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import(SecurityConfigurations.class)
    static class Config {
        
        @Bean
        UsuarioRepository usuarioRepository() {
            return mock(UsuarioRepository.class);
        }
        
        @Bean
        TokenService tokenService() {
            return mock(TokenService.class);
        }
        
        @Bean
        SecurityFilter securityFilter(TokenService tokens, UsuarioRepository usuarios) {
            return new SecurityFilter(tokens, usuarios);
        }
        
        @Bean
        UserDetailsService userDetailsService() {
            return (nome)->{
                throw new UsernameNotFoundException(nome);
            };
        }
        
        @Bean
        CategoriaService categoriaService() {
            return mock(CategoriaService.class);
        }
        
        @Bean
        RequestValidator requestValidator() {
            return mock(RequestValidator.class);
        }
        
        @Bean
        CategoriaController categoriaController(CategoriaService service, RequestValidator validator) {
            return new CategoriaController(service, validator);
        }
        
        @Bean
        GlobalExceptionHandler globalExceptionHandler() {
            return new GlobalExceptionHandler();
        }
    }
    @Autowired
    WebApplicationContext context;
    @Autowired
    CategoriaService categorias;
    @Autowired
    UsuarioRepository usuarios;
    @Autowired
    TokenService tokens;
    MockMvc mvc;
    
    @BeforeEach
    void preparar() {
        reset(categorias, usuarios, tokens);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(categorias.buscarPorId(1L)).thenReturn(new CategoriaResumoDTO(1L, "Romance", List.of()));
        when(categorias.cadastrar(any())).thenReturn(new CategoriaRespostaDTO(1L, "Romance"));
    }
    
    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }
    
    @Test
    void catalogoPublico() throws Exception {
        mvc.perform(get("/categorias/1")).andExpect(status().isOk());
    }
    
    @Test
    void escritaSemTokenRetorna401() throws Exception {
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Romance\"}")).andExpect(status().isUnauthorized());
        verify(categorias, never()).cadastrar(any());
    }
    
    @Test
    void leitorNaoAlteraCatalogo() throws Exception {
        mvc.perform(post("/categorias").with(user("leitor").roles("LEITOR")).contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Romance\"}")).andExpect(status().isForbidden());
        verify(categorias, never()).cadastrar(any());
    }
    
    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "BIBLIOTECARIO"})
    void perfilAdministrativoAlteraCatalogo(String role) throws Exception {
        mvc.perform(post("/categorias").with(user("operador").roles(role)).contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Romance\"}")).andExpect(status().isCreated());
        verify(categorias).cadastrar(any());
    }
    
    @Test
    void bearerComIdIncorretoRetorna401() throws Exception {
        Usuario u = Fixtures.usuario(1, TipoUsuario.ADMIN);
        when(tokens.validarIdentidade("teste")).thenReturn(new TokenService.IdentidadeToken(u.getEmail(), 2L));
        when(usuarios.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        mvc.perform(post("/categorias").header("Authorization", "Bearer teste").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Romance\"}")).andExpect(status().isUnauthorized());
    }
    
    @Test
    void bearerValidoUsaPerfilDoBanco() throws Exception {
        Usuario u = Fixtures.usuario(1, TipoUsuario.BIBLIOTECARIO);
        when(tokens.validarIdentidade("teste")).thenReturn(new TokenService.IdentidadeToken(u.getEmail(), 1L));
        when(usuarios.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        mvc.perform(post("/categorias").header("Authorization", "Bearer teste").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Romance\"}")).andExpect(status().isCreated());
    }
}
