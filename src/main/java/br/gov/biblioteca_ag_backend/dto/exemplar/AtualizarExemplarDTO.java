package br.gov.biblioteca_ag_backend.dto.exemplar;

import br.gov.biblioteca_ag_backend.enums.StatusExemplar;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AtualizarExemplarDTO(

        @Positive(message = "O ID do livro deve ser positivo.")
        Long id_livro,

        @Size(max = 255, message = "A localização deve ter no máximo 255 caracteres.")
        String localizacaoEstante,

        StatusExemplar status,

        @Size(max = 255, message = "O tombamento deve ter no máximo 255 caracteres.")
        @Pattern(
                regexp = "(?s).*\\S.*",
                message = "O número de tombamento não pode ficar em branco."
        )
        String nTombamento

) {
}