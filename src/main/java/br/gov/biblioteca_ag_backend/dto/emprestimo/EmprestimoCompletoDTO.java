package br.gov.biblioteca_ag_backend.dto.emprestimo;

import br.gov.biblioteca_ag_backend.dto.exemplar.ExemplarRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.usuario.UsuarioRespostaDTO;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;
import br.gov.biblioteca_ag_backend.model.Emprestimo;

import java.time.LocalDateTime;

public record EmprestimoCompletoDTO(

        Long id,

        UsuarioRespostaDTO usuario,

        ExemplarRespostaDTO exemplar,

        Long id_reserva,

        LocalDateTime dataEmprestimo,
        LocalDateTime dataPrevisaoDevolucao,
        LocalDateTime dataDevolucaoReal,

        StatusEmprestimo statusEmprestimo,

        int quantidadeRenovacoes

) {

    public static EmprestimoCompletoDTO fromEntity(
            Emprestimo emprestimo
    ) {

        return new EmprestimoCompletoDTO(

                emprestimo.getId(),

                UsuarioRespostaDTO.fromEntity(
                        emprestimo.getUsuario()
                ),

                ExemplarRespostaDTO.fromEntity(
                        emprestimo.getExemplar()
                ),

                emprestimo.getReserva() != null
                        ? emprestimo.getReserva().getId()
                        : null,

                emprestimo.getDataEmprestimo(),
                emprestimo.getDataPrevisaoDevolucao(),
                emprestimo.getDataDevolucaoReal(),

                emprestimo.getStatusEfetivo(),

                emprestimo.getQuantidadeRenovacoes()
        );
    }
}