package br.gov.biblioteca_ag_backend.service;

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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class CapaStorageServiceTest {
    CapaStorageService service = new CapaStorageService("https://teste.example.test/", "chave-ficticia", "capas");
    
    @Test
    void normalizaTitulo() {
        assertEquals("https://teste.example.test/storage/v1/object/public/capas/acao-e-reacao-10/capa.webp", service.gerarUrlPublica("A\u00e7\u00e3o e Rea\u00e7\u00e3o", 10L));
    }
    
    @Test
    void fallbackParaTituloSemCaracteresAscii() {
        assertTrue(service.gerarUrlPublica("!!!", 10L).endsWith("/livro-10/capa.webp"));
    }
    
    @Test
    void rejeitaIdInvalido() {
        assertThrows(IllegalArgumentException.class, ()->service.gerarUrlPublica("Livro", 0L));
    }
    
    @Test
    void rejeitaHttp() {
        assertThrows(IllegalArgumentException.class, ()->new CapaStorageService("http://teste.example.test", "chave", "capas"));
    }
    
    @Test
    void rejeitaBucketInvalido() {
        assertThrows(IllegalArgumentException.class, ()->new CapaStorageService("https://teste.example.test", "chave", "../capas"));
    }
    
    @Test
    void rejeitaUrlExternaSemFazerRequisicao() {
        assertThrows(RequestValidationException.class, ()->service.excluir("https://outro.example.test/capa.webp"));
    }
    
    @Test
    void rejeitaPathTraversal() {
        assertThrows(RequestValidationException.class, ()->service.excluir("https://teste.example.test/storage/v1/object/public/capas/../capa.webp"));
    }
    
    @Test
    void comparaMesmoObjeto() {
        String url = service.gerarUrlPublica("Livro", 10L);
        assertTrue(service.mesmoObjeto(url, url));
        assertFalse(service.mesmoObjeto(url, service.gerarUrlPublica("Livro", 11L)));
    }
    
    @Test
    void rejeitaArquivoVazio() {
        assertThrows(RequestValidationException.class, ()->service.salvar(new MockMultipartFile("capa", new byte[0]), "Livro", 10L));
    }
    
    @Test
    void rejeitaMimeFalsoSemFazerRequisicao() {
        var arquivo = new MockMultipartFile("capa", "fake.png", "image/png", new byte[]{1, 2, 3, 4});
        assertThrows(RequestValidationException.class, ()->service.salvar(arquivo, "Livro", 10L));
    }
    
    @Test
    void rejeitaArquivoAcimaDe10MiB() {
        MultipartFile f = mock(MultipartFile.class);
        when(f.getSize()).thenReturn(10L * 1024 * 1024 + 1);
        assertThrows(RequestValidationException.class, ()->service.salvar(f, "Livro", 10L));
    }
}
