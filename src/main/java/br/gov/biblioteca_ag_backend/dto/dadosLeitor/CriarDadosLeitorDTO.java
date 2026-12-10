package br.gov.biblioteca_ag_backend.dto.dadosLeitor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CriarDadosLeitorDTO(

        @NotNull(message = "A data de nascimento é obrigatória.")
        @Past(message = "A data de nascimento deve estar no passado.")
        LocalDate dataNascimento,

        @Size(max = 255, message = "O logradouro deve ter no máximo 255 caracteres.")
        String logradouro,

        @Size(max = 255, message = "O número deve ter no máximo 255 caracteres.")
        String numero,

        @Size(max = 255, message = "O complemento deve ter no máximo 255 caracteres.")
        String complemento,

        @Size(max = 255, message = "O bairro deve ter no máximo 255 caracteres.")
        String bairro,

        @Size(max = 100, message = "O nome do responsável deve ter no máximo 100 caracteres.")
        @Pattern(regexp = "(?s).*\\S.*", message = "O nome do responsável não pode ficar em branco.")
        String nomeResponsavel,

        @Size(max = 100, message = "O contato do responsável deve ter no máximo 100 caracteres.")
        @Pattern(regexp = "(?s).*\\S.*", message = "O contato do responsável não pode ficar em branco.")
        String contatoResponsavel,

        Boolean consentimentoResponsavel

) {
}