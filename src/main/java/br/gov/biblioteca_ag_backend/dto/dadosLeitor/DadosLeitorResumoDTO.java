package br.gov.biblioteca_ag_backend.dto.dadosLeitor;

import br.gov.biblioteca_ag_backend.model.DadosLeitor;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DadosLeitorResumoDTO(

        LocalDate dataNascimento,
        boolean menorDeDozeAnos,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String nomeResponsavel,
        String contatoResponsavel,
        LocalDateTime consentimentoResponsavelEm,
        boolean bloqueado,
        String motivoBloqueio,
        LocalDate bloqueadoAte

) {

    public static DadosLeitorResumoDTO fromEntity(
            DadosLeitor dadosLeitor
    ) {

        return new DadosLeitorResumoDTO(
                dadosLeitor.getDataNascimento(),
                dadosLeitor.isMenorDeDozeAnos(),
                dadosLeitor.getLogradouro(),
                dadosLeitor.getNumero(),
                dadosLeitor.getComplemento(),
                dadosLeitor.getBairro(),
                dadosLeitor.getNomeResponsavel(),
                dadosLeitor.getContatoResponsavel(),
                dadosLeitor.getConsentimentoResponsavelEm(),
                dadosLeitor.estaBloqueado(),
                dadosLeitor.getMotivoBloqueio(),
                dadosLeitor.getBloqueioAte()
        );
    }
}