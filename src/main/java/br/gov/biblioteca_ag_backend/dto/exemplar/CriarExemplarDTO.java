package br.gov.biblioteca_ag_backend.dto.exemplar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CriarExemplarDTO(

        @NotNull(message = "O ID do livro é obrigatório.")
        @Positive(message = "O ID do livro deve ser positivo.")
        Long id_livro,

        @Size(max = 255, message = "A localização deve ter no máximo 255 caracteres.")
        String localizacaoEstante,

        @Size(max = 255, message = "O tombamento deve ter no máximo 255 caracteres.")
        @NotBlank(message = "O número de tombamento é obrigatório.")
        String nTombamento

) {
}