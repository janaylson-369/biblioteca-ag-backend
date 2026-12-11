package br.gov.biblioteca_ag_backend.dto.emprestimo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CriarEmprestimoDTO(

        @NotNull(message = "O identificador do usuário é obrigatório.")
        @Positive(message = "O identificador do usuário deve ser positivo.")
        Long id_usuario,

        @NotNull(message = "O identificador do exemplar é obrigatório.")
        @Positive(message = "O identificador do exemplar deve ser positivo.")
        Long id_exemplar,

        @NotNull(message = "A quantidade de dias é obrigatória.")
        @Min(value = 3, message = "O prazo mínimo é de 3 dias.")
        @Max(value = 30, message = "O prazo máximo é de 30 dias.")
        Long diasEmprestimo

) {
}