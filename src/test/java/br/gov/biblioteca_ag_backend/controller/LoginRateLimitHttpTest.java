package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.autenticacao.AutenticacaoDTO;
import br.gov.biblioteca_ag_backend.dto.autenticacao.TokenDTO;
import br.gov.biblioteca_ag_backend.exceptions.GlobalExceptionHandler;
import br.gov.biblioteca_ag_backend.service.AutenticacaoService;
import br.gov.biblioteca_ag_backend.service.LoginRateLimitService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LoginRateLimitHttpTest {

    private AutenticacaoService autenticacao;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        autenticacao = mock(AutenticacaoService.class);
        var controller = new AuthController(autenticacao,
                new LoginRateLimitService(20, 5, 120, 1000), mock(RequestValidator.class));
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ResultActions login(String email, String ip) throws Exception {
        return mvc.perform(post("/auth/login")
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s", "senha":"senha123"}
                        """.formatted(email)));
    }

    @Test
    void sextaTentativaRetorna429SemChamarAutenticacao() throws Exception {
        when(autenticacao.autenticar(any())).thenThrow(new BadCredentialsException("interna"));
        for (int i = 0; i < 5; i++) {
            login("leitor@example.test", "192.0.2.1").andExpect(status().isUnauthorized());
        }
        login("leitor@example.test", "192.0.2.2")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.errors.autenticacao").exists())
                .andExpect(jsonPath("$.segundosRestantes").isNumber());
        verify(autenticacao, times(5)).autenticar(any());
    }

    @Test
    void loginValidoResetaEmailSemAlterarContratoDeToken() throws Exception {
        when(autenticacao.autenticar(any()))
                .thenThrow(new BadCredentialsException("interna"))
                .thenReturn(new TokenDTO("jwt-teste"));
        login("leitor@example.test", "192.0.2.1").andExpect(status().isUnauthorized());
        for (int i = 0; i < 6; i++) {
            login("leitor@example.test", "192.0.2.1")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").value("jwt-teste"));
        }
        verify(autenticacao, times(7)).autenticar(any(AutenticacaoDTO.class));
    }

    @Test
    void cabecalhoForjadoNaoContornaLimiteDoIp() throws Exception {
        when(autenticacao.autenticar(any())).thenThrow(new BadCredentialsException("interna"));
        for (int i = 0; i < 21; i++) {
            var resposta = mvc.perform(post("/auth/login")
                    .with(request -> {
                        request.setRemoteAddr("192.0.2.1");
                        return request;
                    })
                    .header("X-Forwarded-For", "198.51.100." + (i + 1))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"email":"leitor%d@example.test", "senha":"senha123"}
                            """.formatted(i)));
            if (i < 20) {
                resposta.andExpect(status().isUnauthorized());
            } else {
                resposta.andExpect(status().isTooManyRequests());
            }
        }
        verify(autenticacao, times(20)).autenticar(any());
    }
}
