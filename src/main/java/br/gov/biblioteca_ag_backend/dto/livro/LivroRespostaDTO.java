package br.gov.biblioteca_ag_backend.dto.livro;

import br.gov.biblioteca_ag_backend.dto.autor.AutorRespostaDTO;
import br.gov.biblioteca_ag_backend.model.Livro;

import java.util.List;

public record LivroRespostaDTO(

        Long id,
        String categoria,
        String titulo,
        String isbn,
        String sinopse,
        Integer anoPublicacao,
        String capa,
        String editora,
        List<AutorRespostaDTO> autores,
        long exemplaresDisponiveis

) {

    public static LivroRespostaDTO fromEntity(Livro livro) {

        return new LivroRespostaDTO(
                livro.getId(),

                livro.getCategoria() != null
                        ? livro.getCategoria().getNome()
                        : "",

                livro.getTitulo(),
                livro.getIsbn(),
                livro.getSinopse(),
                livro.getAnoPublicacao(),
                livro.getCapa(),
                livro.getEditora(),

                livro.getAutores()
                        .stream()
                        .map(AutorRespostaDTO::fromEntity)
                        .toList(),

                livro.obterExemplaresDisponiveis()
        );
    }
}