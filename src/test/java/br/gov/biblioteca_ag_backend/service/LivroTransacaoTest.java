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
import br.gov.biblioteca_ag_backend.dto.livro.CriarLivroDTO;
import org.springframework.transaction.support.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class LivroTransacaoTest {
    LivroRepository livros;
    CapaStorageService capas;
    LivroService service;
    Livro livro;
    MultipartFile arquivo;
    
    @BeforeEach
    void preparar() {
        livros = mock(LivroRepository.class);
        capas = mock(CapaStorageService.class);
        service = new LivroService(livros, mock(AutorRepository.class), mock(CategoriaRepository.class), capas);
        livro = Fixtures.livro(10);
        livro.setCapa("antiga");
        arquivo = new MockMultipartFile("capa", new byte[]{1});
        when(livros.findById(10L)).thenReturn(Optional.of(livro));
        TransactionSynchronizationManager.initSynchronization();
    }
    
    @AfterEach
    void limpar() {
        TransactionSynchronizationManager.clearSynchronization();
    }
    
    void novaCapa(boolean mesmo) {
        when(capas.gerarUrlPublica("Livro 10", 10L)).thenReturn(mesmo ? "antiga" : "nova");
        when(capas.mesmoObjeto(eq("antiga"), anyString())).thenReturn(mesmo);
        when(capas.salvar(arquivo, "Livro 10", 10L, mesmo)).thenReturn(mesmo ? "antiga" : "nova");
        service.atualizar(10L, null, arquivo);
    }
    
    @Test
    void exclusaoAntigaApenasAposCommit() {
        novaCapa(false);
        verify(capas, never()).excluir(anyString());
        for (var s : TransactionSynchronizationManager.getSynchronizations()) {
            s.afterCommit();
            s.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        }
        verify(capas).excluir("antiga");
        verify(capas, never()).excluir("nova");
    }
    
    @Test
    void rollbackExcluiSomenteNova() {
        novaCapa(false);
        for (var s : TransactionSynchronizationManager.getSynchronizations()) s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(capas).excluir("nova");
        verify(capas, never()).excluir("antiga");
    }
    
    @Test
    void sobrescritaNaoExcluiObjetoCompartilhado() {
        novaCapa(true);
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
        verify(capas, never()).excluir(anyString());
    }
    
    @Test
    void cadastroRegistraLimpezaEmRollback() {
        when(livros.saveAndFlush(any(Livro.class))).thenAnswer((i)->{
            Livro l = i.getArgument(0);
            l.setId(10L);
            return l;
        });
        when(capas.salvar(arquivo, "Novo", 10L)).thenReturn("nova");
        service.cadastrar(new CriarLivroDTO(null, null, "Novo", null, null, null, null), arquivo);
        for (var s : TransactionSynchronizationManager.getSynchronizations()) s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(capas).excluir("nova");
    }
    
    @Test
    void falhaNoFlushInicialImpedeUpload() {
        doThrow(new org.springframework.dao.DataIntegrityViolationException("falha simulada")).when(livros).flush();
        when(capas.gerarUrlPublica("Livro 10", 10L)).thenReturn("nova");
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, ()->service.atualizar(10L, null, arquivo));
        verify(capas, never()).salvar(any(), anyString(), anyLong(), anyBoolean());
    }
}
