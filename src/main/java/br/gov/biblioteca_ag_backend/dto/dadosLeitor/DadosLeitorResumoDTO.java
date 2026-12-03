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
    public static DadosLeitorResumoDTO fromEntity(DadosLeitor d) {
        return new DadosLeitorResumoDTO(
                d.getDataNascimento(),
                d.isMenorDeDozeAnos(),
                d.getLogradouro(),
                d.getNumero(),
                d.getComplemento(),
                d.getBairro(),
                d.getNomeResponsavel(),
                d.getContatoResponsavel(),
                d.getConsentimentoResponsavelEm(),
                d.estaBloqueado(),
                d.getMotivoBloqueio(),
                d.getBloqueioAte()
        );
    }
}