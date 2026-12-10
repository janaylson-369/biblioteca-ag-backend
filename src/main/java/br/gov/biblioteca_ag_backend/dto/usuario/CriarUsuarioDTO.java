package br.gov.biblioteca_ag_backend.dto.usuario;

import jakarta.validation.constraints.*;

public record CriarUsuarioDTO(

        @NotBlank(message = "O nome não pode ficar em branco.")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
        String nome,

        @Size(min = 1, max = 20, message = "O telefone deve ter entre 1 e 20 caracteres.")
        @Pattern(regexp = "(?s).*\\S.*", message = "O telefone não pode ficar em branco.")
        String telefone,

        @NotBlank(message = "O e-mail é obrigatório.")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
        @Email(message = "Informe um e-mail válido.")
        String email,

        @NotBlank(message = "A senha é obrigatória.")
        @Size(min = 5, max = 72, message = "A senha deve ter entre 5 e 72 caracteres.")
        String senha_normal

) {
}