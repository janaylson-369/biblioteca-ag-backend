package br.gov.biblioteca_ag_backend.dto.livro;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AtualizarLivroDTO(

        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres.")
        @Pattern(regexp = "(?s).*\\S.*", message = "O título não pode ficar em branco.")
        String titulo,

        @Size(max = 20, message = "O ISBN deve ter no máximo 20 caracteres.")
        @Pattern(regexp = "(?s).*\\S.*", message = "O ISBN não pode ficar em branco.")
        String isbn,

        @Size(max = 255, message = "A editora deve ter no máximo 255 caracteres.")
        String editora,

        String sinopse,

        Integer anoPublicacao,

        @Positive
        Long id_categoria,

        Set<@NotNull @Positive Long> id_autores

) {
}