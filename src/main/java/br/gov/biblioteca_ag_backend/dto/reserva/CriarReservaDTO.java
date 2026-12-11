package br.gov.biblioteca_ag_backend.dto.reserva;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CriarReservaDTO(

        @NotNull(message = "O identificador do livro é obrigatório.")
        @Positive(message = "O identificador do livro deve ser positivo.")
        Long id_livro,

        @NotNull(message = "O identificador do usuário é obrigatório.")
        @Positive(message = "O identificador do usuário deve ser positivo.")
        Long id_usuario

) {
}