package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.categoria.CategoriaRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.categoria.CategoriaResumoDTO;
import br.gov.biblioteca_ag_backend.dto.categoria.CriarCategoriaDTO;

import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;

import br.gov.biblioteca_ag_backend.model.Categoria;
import br.gov.biblioteca_ag_backend.model.Livro;

import br.gov.biblioteca_ag_backend.repository.CategoriaRepository;
import br.gov.biblioteca_ag_backend.repository.LivroRepository;

import br.gov.biblioteca_ag_backend.validation.PaginacaoValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class CategoriaService {

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of(
                    "id",
                    "nome"
            );

    private final CategoriaRepository categoriaRepository;
    private final LivroRepository livroRepository;

    public CategoriaService(
            CategoriaRepository categoriaRepository,
            LivroRepository livroRepository
    ) {
        this.categoriaRepository = categoriaRepository;
        this.livroRepository = livroRepository;
    }

    @Transactional
    public CategoriaRespostaDTO cadastrar(CriarCategoriaDTO dto) {

        Categoria categoria = new Categoria();

        categoria.setNome(dto.nome());

        Categoria salva = categoriaRepository.save(categoria);

        return CategoriaRespostaDTO.fromEntity(salva);
    }

    @Transactional(readOnly = true)
    public CategoriaResumoDTO buscarPorId(Long id) {

        Categoria categoria = obterCategoria(id);

        return CategoriaResumoDTO.fromEntity(categoria);
    }

    @Transactional(readOnly = true)
    public Page<CategoriaRespostaDTO> listarTodos(
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return categoriaRepository.findAll(paginacao)
                .map(CategoriaRespostaDTO::fromEntity);
    }

    @Transactional
    public CategoriaRespostaDTO atualizar(
            Long id,
            CriarCategoriaDTO dto
    ) {

        Categoria categoria = obterCategoria(id);

        categoria.setNome(dto.nome());

        return CategoriaRespostaDTO.fromEntity(categoria);
    }

    @Transactional
    public void excluir(Long id) {

        Categoria categoria = obterCategoria(id);

        List<Livro> livros =
                livroRepository.findByCategoria_Id(id);

        for (Livro livro : livros) {
            livro.setCategoria(null);
        }

        categoriaRepository.delete(categoria);
    }

    // ==================================================
    // BUSCA DE ENTIDADES
    // ==================================================

    private Categoria obterCategoria(Long id) {

        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id categoria",
                        String.format(
                                "Categoria de id %d inexistente.",
                                id
                        )
                ));
    }
}