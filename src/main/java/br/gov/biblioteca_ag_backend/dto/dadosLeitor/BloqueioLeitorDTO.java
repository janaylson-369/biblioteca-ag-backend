package br.gov.biblioteca_ag_backend.dto.dadosLeitor;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BloqueioLeitorDTO(

        @NotBlank(message = "O motivo do bloqueio é obrigatório.")
        @Size(max = 255)
        String motivo,

        @NotNull(message = "A data final do bloqueio é obrigatória.")
        @FutureOrPresent(
                message = "A data deve ser hoje ou uma data futura."
        )
        LocalDate ate

) {
}