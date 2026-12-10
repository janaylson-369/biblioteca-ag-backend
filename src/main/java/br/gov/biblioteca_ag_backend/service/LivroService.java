package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.livro.AtualizarLivroDTO;
import br.gov.biblioteca_ag_backend.dto.livro.CriarLivroDTO;
import br.gov.biblioteca_ag_backend.dto.livro.LivroRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.livro.LivroResumoDTO;

import br.gov.biblioteca_ag_backend.exceptions.EmptyRequestException;
import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;

import br.gov.biblioteca_ag_backend.model.Autor;
import br.gov.biblioteca_ag_backend.model.Categoria;
import br.gov.biblioteca_ag_backend.model.Livro;

import br.gov.biblioteca_ag_backend.repository.AutorRepository;
import br.gov.biblioteca_ag_backend.repository.CategoriaRepository;
import br.gov.biblioteca_ag_backend.repository.LivroRepository;

import br.gov.biblioteca_ag_backend.validation.PaginacaoValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LivroService {

    private static final Logger log =
            LoggerFactory.getLogger(LivroService.class);

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of(
                    "id",
                    "titulo",
                    "isbn",
                    "editora",
                    "anoPublicacao"
            );

    private final LivroRepository livroRepository;
    private final AutorRepository autorRepository;
    private final CategoriaRepository categoriaRepository;
    private final CapaStorageService capaStorageService;

    public LivroService(
            LivroRepository livroRepository,
            AutorRepository autorRepository,
            CategoriaRepository categoriaRepository,
            CapaStorageService capaStorageService
    ) {
        this.livroRepository = livroRepository;
        this.autorRepository = autorRepository;
        this.categoriaRepository = categoriaRepository;
        this.capaStorageService = capaStorageService;
    }

    @Transactional
    public LivroRespostaDTO cadastrar(
            CriarLivroDTO dto,
            MultipartFile arquivoCapa
    ) {

        validarIsbn(dto.isbn(), null);

        Livro livro = new Livro();

        livro.setTitulo(dto.titulo());
        livro.setIsbn(dto.isbn());
        livro.setEditora(dto.editora());
        livro.setSinopse(dto.sinopse());
        livro.setAnoPublicacao(dto.anoPublicacao());

        if (dto.id_categoria() != null) {
            livro.setCategoria(
                    obterCategoria(dto.id_categoria())
            );
        }

        if (dto.id_autores() != null) {
            atualizarAutores(livro, dto.id_autores());
        }

        String caminhoCapa =
                capaStorageService.salvar(arquivoCapa);

        excluirSeRollback(caminhoCapa);

        livro.setCapa(caminhoCapa);

        Livro salvo = livroRepository.save(livro);

        return LivroRespostaDTO.fromEntity(salvo);
    }

    @Transactional(readOnly = true)
    public Page<LivroRespostaDTO> listarTodos(
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return livroRepository.findAll(paginacao)
                .map(LivroRespostaDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public LivroResumoDTO buscarPorId(Long id) {

        Livro livro = obterLivro(id);

        return LivroResumoDTO.fromEntity(livro);
    }

    @Transactional(readOnly = true)
    public Page<LivroRespostaDTO> buscar(
            String titulo,
            String autor,
            Long categoriaId,
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return livroRepository.buscarComFiltros(
                        normalizarFiltro(titulo),
                        normalizarFiltro(autor),
                        categoriaId,
                        paginacao
                )
                .map(LivroRespostaDTO::fromEntity);
    }

    @Transactional
    public LivroRespostaDTO atualizar(
            Long id,
            AtualizarLivroDTO dto,
            MultipartFile novaCapa
    ) {

        Livro livro = obterLivro(id);

        boolean possuiNovaCapa =
                novaCapa != null && !novaCapa.isEmpty();

        if (dto == null && !possuiNovaCapa) {

            throw new EmptyRequestException(
                    "dados",
                    "Informe os dados ou uma nova capa para atualização."
            );
        }

        if (dto != null) {

            if (dto.titulo() != null) {
                livro.setTitulo(dto.titulo());
            }

            if (dto.isbn() != null) {

                validarIsbn(dto.isbn(), id);

                livro.setIsbn(dto.isbn());
            }

            if (dto.editora() != null) {
                livro.setEditora(dto.editora());
            }

            if (dto.sinopse() != null) {
                livro.setSinopse(dto.sinopse());
            }

            if (dto.anoPublicacao() != null) {
                livro.setAnoPublicacao(dto.anoPublicacao());
            }

            if (dto.id_categoria() != null) {
                livro.setCategoria(
                        obterCategoria(dto.id_categoria())
                );
            }

            if (dto.id_autores() != null) {
                atualizarAutores(
                        livro,
                        dto.id_autores()
                );
            }
        }

        if (possuiNovaCapa) {
            substituirCapa(livro, novaCapa);
        }

        return LivroRespostaDTO.fromEntity(livro);
    }

    @Transactional
    public LivroRespostaDTO atualizarCompleto(
            Long id,
            CriarLivroDTO dto,
            MultipartFile novaCapa
    ) {

        Livro livro = obterLivro(id);

        validarIsbn(dto.isbn(), id);

        livro.setTitulo(dto.titulo());
        livro.setIsbn(dto.isbn());
        livro.setEditora(dto.editora());
        livro.setSinopse(dto.sinopse());
        livro.setAnoPublicacao(dto.anoPublicacao());

        if (dto.id_categoria() != null) {

            livro.setCategoria(
                    obterCategoria(dto.id_categoria())
            );

        } else {

            livro.setCategoria(null);
        }

        Set<Long> idsAutores = dto.id_autores() == null
                ? Set.of()
                : dto.id_autores();

        atualizarAutores(livro, idsAutores);

        if (novaCapa != null && !novaCapa.isEmpty()) {
            substituirCapa(livro, novaCapa);
        }

        return LivroRespostaDTO.fromEntity(livro);
    }

    @Transactional
    public void deletar(Long id) {

        Livro livro = obterLivro(id);

        atualizarAutores(livro, Set.of());

        String capa = livro.getCapa();

        livroRepository.delete(livro);

        excluirAposCommit(capa);
    }

    // ==================================================
    // BUSCA DE ENTIDADES
    // ==================================================

    private Livro obterLivro(Long id) {

        return livroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id_livro",
                        "Livro com id " + id + " não encontrado."
                ));
    }

    private Categoria obterCategoria(Long id) {

        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id_categoria",
                        "Categoria com id " + id + " não encontrada."
                ));
    }

    private Set<Autor> buscarAutores(Set<Long> idsAutores) {

        if (idsAutores.stream().anyMatch(id -> id == null)) {

            throw new RequestValidationException(
                    "id_autores",
                    "A lista de autores não pode conter IDs nulos."
            );
        }

        List<Autor> encontrados =
                autorRepository.findAllById(idsAutores);

        if (encontrados.size() != idsAutores.size()) {

            Set<Long> idsEncontrados = encontrados.stream()
                    .map(Autor::getId)
                    .collect(Collectors.toSet());

            List<Long> idsNaoEncontrados = idsAutores.stream()
                    .filter(id -> !idsEncontrados.contains(id))
                    .toList();

            throw new ResourceNotFoundException(
                    "id_autores",
                    "Autores não encontrados: " + idsNaoEncontrados
            );
        }

        return new HashSet<>(encontrados);
    }

    private String normalizarFiltro(String filtro) {

        return filtro == null ? "" : filtro.strip();
    }

    // ==================================================
    // VALIDAÇÕES
    // ==================================================

    private void validarIsbn(String isbn, Long idLivro) {

        if (isbn == null) {
            return;
        }

        if (isbn.isBlank()) {

            throw new RequestValidationException(
                    "isbn",
                    "O ISBN não pode ser vazio."
            );
        }

        if (isbn.length() > 20) {

            throw new RequestValidationException(
                    "isbn",
                    "O ISBN deve possuir no máximo 20 caracteres."
            );
        }

        boolean isbnExistente;

        if (idLivro == null) {

            isbnExistente =
                    livroRepository.existsByIsbn(isbn);

        } else {

            isbnExistente =
                    livroRepository.existsByIsbnAndIdNot(
                            isbn,
                            idLivro
                    );
        }

        if (isbnExistente) {

            throw new ResourceAlreadyExistsException(
                    "isbn",
                    "Já existe um livro cadastrado com o ISBN " + isbn
            );
        }
    }

    // ==================================================
    // RELACIONAMENTO ENTRE LIVROS E AUTORES
    // ==================================================

    private void atualizarAutores(
            Livro livro,
            Set<Long> idsAutores
    ) {

        Set<Autor> novosAutores = idsAutores.isEmpty()
                ? new HashSet<>()
                : buscarAutores(idsAutores);

        for (Autor autor : new HashSet<>(livro.getAutores())) {
            livro.removerAutor(autor);
        }

        for (Autor autor : novosAutores) {
            livro.adicionarAutor(autor);
        }
    }

    // ==================================================
    // ARMAZENAMENTO DE CAPAS E TRANSAÇÕES
    // ==================================================

    private void substituirCapa(
            Livro livro,
            MultipartFile novaCapa
    ) {

        String capaAntiga = livro.getCapa();

        String capaNova =
                capaStorageService.salvar(novaCapa);

        excluirSeRollback(capaNova);

        livro.setCapa(capaNova);

        excluirAposCommit(capaAntiga);
    }

    private void excluirAposCommit(String caminho) {

        if (caminho == null || caminho.isBlank()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        try {

                            capaStorageService.excluir(caminho);

                        } catch (RuntimeException e) {

                            log.error(
                                    "Falha ao excluir capa antiga: {}",
                                    caminho,
                                    e
                            );
                        }
                    }
                }
        );
    }

    private void excluirSeRollback(String caminho) {

        if (caminho == null || caminho.isBlank()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_ROLLED_BACK) {

                            try {

                                capaStorageService.excluir(caminho);

                            } catch (RuntimeException e) {

                                log.error(
                                        "Falha ao limpar capa nova: {}",
                                        caminho,
                                        e
                                );
                            }
                        }
                    }
                }
        );
    }
}