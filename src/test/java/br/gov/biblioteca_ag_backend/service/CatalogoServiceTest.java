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
import br.gov.biblioteca_ag_backend.dto.autor.*;
import br.gov.biblioteca_ag_backend.dto.categoria.*;
import br.gov.biblioteca_ag_backend.dto.livro.*;
import br.gov.biblioteca_ag_backend.dto.exemplar.*;

class CatalogoServiceTest {
    AutorRepository autores;
    CategoriaRepository categorias;
    LivroRepository livros;
    ExemplarRepository exemplares;
    CapaStorageService capas;
    AutorService autorService;
    CategoriaService categoriaService;
    LivroService livroService;
    ExemplarService exemplarService;
    Livro livro;
    Autor autor;
    Categoria categoria;
    Exemplar exemplar;
    
    @BeforeEach
    void preparar() {
        autores = mock(AutorRepository.class);
        categorias = mock(CategoriaRepository.class);
        livros = mock(LivroRepository.class);
        exemplares = mock(ExemplarRepository.class);
        capas = mock(CapaStorageService.class);
        autorService = new AutorService(autores, livros);
        categoriaService = new CategoriaService(categorias, livros);
        livroService = new LivroService(livros, autores, categorias, capas);
        exemplarService = new ExemplarService(exemplares, livros);
        livro = Fixtures.livro(10);
        autor = new Autor("Autor");
        autor.setId(30L);
        categoria = new Categoria("Categoria");
        categoria.setId(40L);
        exemplar = Fixtures.exemplar(20, livro);
        when(livros.findById(10L)).thenReturn(Optional.of(livro));
        when(autores.findById(30L)).thenReturn(Optional.of(autor));
        when(categorias.findById(40L)).thenReturn(Optional.of(categoria));
        when(exemplares.findById(20L)).thenReturn(Optional.of(exemplar));
        when(livros.findAllById(any())).thenReturn(List.of(livro));
        when(autores.findAllById(any())).thenReturn(List.of(autor));
    }
    
    @Test
    void cadastraCategoria() {
        when(categorias.save(any(Categoria.class))).thenAnswer((i)->i.getArgument(0));
        assertEquals("Romance", categoriaService.cadastrar(new CriarCategoriaDTO("Romance")).nome());
    }
    
    @Test
    void categoriaInexistente() {
        assertThrows(ResourceNotFoundException.class, ()->categoriaService.buscarPorId(999L));
    }
    
    @Test
    void exclusaoCategoriaDesvinculaLivros() {
        livro.setCategoria(categoria);
        when(livros.findByCategoria_Id(40L)).thenReturn(List.of(livro));
        categoriaService.excluir(40L);
        assertNull(livro.getCategoria());
        verify(categorias).delete(categoria);
    }
    
    @Test
    void associaAutorNosDoisLados() {
        autorService.adicionarLivros(30L, List.of(10L));
        assertTrue(livro.getAutores().contains(autor));
        assertTrue(autor.getLivros().contains(livro));
    }
    
    @Test
    void removeAutorNosDoisLados() {
        livro.adicionarAutor(autor);
        autorService.removerLivros(30L, List.of(10L));
        assertFalse(livro.getAutores().contains(autor));
        assertFalse(autor.getLivros().contains(livro));
    }
    
    @Test
    void rejeitaAssociacaoRepetida() {
        livro.adicionarAutor(autor);
        assertThrows(ResourceAlreadyExistsException.class, ()->autorService.adicionarLivros(30L, List.of(10L)));
    }
    
    @Test
    void rejeitaExclusaoAutorVinculado() {
        livro.adicionarAutor(autor);
        assertThrows(RequestValidationException.class, ()->autorService.excluir(30L));
        verify(autores, never()).delete(any());
    }
    
    @Test
    void rejeitaListaVaziaDeLivros() {
        assertThrows(EmptyRequestException.class, ()->autorService.adicionarLivros(30L, List.of()));
    }
    
    @Test
    void rejeitaIsbnDuplicado() {
        when(livros.existsByIsbn("123")).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, ()->livroService.cadastrar(new CriarLivroDTO(null, null, "Livro", "123", null, null, null), null));
        verifyNoInteractions(capas);
    }
    
    @Test
    void patchMantemCamposNaoInformados() {
        livro.setIsbn("123");
        livroService.atualizar(10L, new AtualizarLivroDTO("Novo", null, null, null, null, null, null), null);
        assertEquals("123", livro.getIsbn());
        assertEquals("Novo", livro.getTitulo());
    }
    
    @Test
    void patchAtualizaAutoresBidirecionalmente() {
        livroService.atualizar(10L, new AtualizarLivroDTO(null, null, null, null, null, null, Set.of(30L)), null);
        assertTrue(livro.getAutores().contains(autor));
        assertTrue(autor.getLivros().contains(livro));
    }
    
    @Test
    void putRemoveCategoriaEAutoresOmitidos() {
        livro.setCategoria(categoria);
        livro.adicionarAutor(autor);
        livroService.atualizarCompleto(10L, new CriarLivroDTO(null, null, "Novo", null, null, null, null), null);
        assertNull(livro.getCategoria());
        assertTrue(livro.getAutores().isEmpty());
        assertFalse(autor.getLivros().contains(livro));
    }
    
    @Test
    void rejeitaPatchSemCorpoESemCapa() {
        assertThrows(EmptyRequestException.class, ()->livroService.atualizar(10L, null, null));
    }
    
    @Test
    void rejeitaTombamentoDuplicado() {
        when(exemplares.existeTombamento("T-20")).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, ()->exemplarService.cadastrar(new CriarExemplarDTO(10L, "A1", "T-20")));
    }
    
    @Test
    void impedeAlteracaoManualParaEmprestado() {
        assertThrows(RequestValidationException.class, ()->exemplarService.atualizar(20L, new AtualizarExemplarDTO(null, null, StatusExemplar.EMPRESTADO, null)));
    }
    
    @Test
    void impedeLiberacaoManualDeEmprestado() {
        exemplar.setStatus(StatusExemplar.EMPRESTADO);
        assertThrows(RequestValidationException.class, ()->exemplarService.atualizar(20L, new AtualizarExemplarDTO(null, null, StatusExemplar.DISPONIVEL, null)));
    }
    
    @Test
    void permiteManutencao() {
        exemplarService.atualizar(20L, new AtualizarExemplarDTO(null, null, StatusExemplar.MANUTENCAO, null));
        assertEquals(StatusExemplar.MANUTENCAO, exemplar.getStatus());
    }
}
