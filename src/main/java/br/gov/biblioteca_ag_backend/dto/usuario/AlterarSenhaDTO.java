package br.gov.biblioteca_ag_backend.dto.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlterarSenhaDTO(

        @NotBlank(message = "A senha atual é obrigatória.")
        String senhaAtual,

        @NotBlank(message = "A nova senha é obrigatória.")
        @Size(min = 5, max = 72, message = "A nova senha deve ter entre 5 e 72 caracteres.")
        String novaSenha

) {
}