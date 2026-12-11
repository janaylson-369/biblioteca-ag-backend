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
import br.gov.biblioteca_ag_backend.service.CategoriaService;
import br.gov.biblioteca_ag_backend.dto.categoria.CategoriaRespostaDTO;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ContratoHttpTest {
    CategoriaService service;
    MockMvc mvc;
    ValidatorFactory factory;
    
    @BeforeEach
    void preparar() {
        service = mock(CategoriaService.class);
        factory = Validation.buildDefaultValidatorFactory();
        mvc = MockMvcBuilders.standaloneSetup(new CategoriaController(service, new RequestValidator(factory.getValidator()))).setControllerAdvice(new GlobalExceptionHandler()).build();
    }
    
    @AfterEach
    void limpar() {
        factory.close();
    }
    
    @Test
    void retorna201AoCadastrar() throws Exception {
        when(service.cadastrar(any())).thenReturn(new CategoriaRespostaDTO(1L, "Romance"));
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Romance\"}")).andExpect(status().isCreated()).andExpect(jsonPath("$.nome").value("Romance"));
    }
    
    @Test
    void retorna400ParaDtoInvalido() throws Exception {
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"\"}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.nome").exists());
        verifyNoInteractions(service);
    }
    
    @Test
    void retorna400ParaJsonMalformado() throws Exception {
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON).content("{")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.dados").exists());
    }
    
    @Test
    void retorna404ParaIdInexistente() throws Exception {
        when(service.buscarPorId(1L)).thenThrow(new ResourceNotFoundException("id", "Ausente"));
        mvc.perform(get("/categorias/1")).andExpect(status().isNotFound()).andExpect(jsonPath("$.errors.id").value("Ausente"));
    }
    
    @Test
    void retorna409ParaIntegridadeSemExporDetalhes() throws Exception {
        doThrow(new org.springframework.dao.DataIntegrityViolationException("detalhe interno")).when(service).excluir(1L);
        mvc.perform(delete("/categorias/1")).andExpect(status().isConflict()).andExpect(jsonPath("$.errors.integridade").exists()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("detalhe interno"))));
    }
    
    @Test
    void retorna204AoExcluir() throws Exception {
        mvc.perform(delete("/categorias/1")).andExpect(status().isNoContent());
        verify(service).excluir(1L);
    }
}
