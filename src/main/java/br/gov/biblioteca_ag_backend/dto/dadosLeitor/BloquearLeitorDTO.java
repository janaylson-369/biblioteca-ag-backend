package br.gov.biblioteca_ag_backend.dto.dadosLeitor;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BloquearLeitorDTO(
        @NotBlank(message = "O motivo do bloqueio é obrigatório.")
        @Size(max = 255, message = "O motivo deve ter menos de 255 caracteres.")
        String motivo,

        @NotNull(message = "A data limite do bloqueio é obrigatória.")
        @FutureOrPresent(message = "A data de bloqueio deve ser hoje ou futura.")
        LocalDate ate
) {
}