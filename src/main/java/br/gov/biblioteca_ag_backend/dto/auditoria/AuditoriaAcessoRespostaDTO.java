package br.gov.biblioteca_ag_backend.dto.auditoria;

import br.gov.biblioteca_ag_backend.model.AuditoriaAcesso;

import java.time.LocalDateTime;

public record AuditoriaAcessoRespostaDTO(
        Long idAuditoria,
        Long idOperador,
        Long idTitularAfetado,
        String acao,
        String justificativa,
        LocalDateTime dataHora
) {
    public static AuditoriaAcessoRespostaDTO fromEntity(AuditoriaAcesso a) {
        return new AuditoriaAcessoRespostaDTO(
                a.getIdAuditoria(),
                a.getIdOperador(),
                a.getIdTitularAfetado(),
                a.getAcao(),
                a.getJustificativa(),
                a.getDataHora()
        );
    }
}