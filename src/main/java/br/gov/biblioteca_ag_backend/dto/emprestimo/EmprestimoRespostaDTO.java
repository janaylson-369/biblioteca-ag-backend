package br.gov.biblioteca_ag_backend.dto.emprestimo;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;

import br.gov.biblioteca_ag_backend.model.Emprestimo;
import br.gov.biblioteca_ag_backend.model.Exemplar;
import br.gov.biblioteca_ag_backend.model.Usuario;

import java.time.LocalDateTime;

public record EmprestimoRespostaDTO(

        Long id,

        Long id_usuario,
        String nome_usuario,

        Long id_exemplar,
        String titulo,

        LocalDateTime dataPrevisaoDevolucao,

        StatusEmprestimo statusEmprestimo

) {

    public static EmprestimoRespostaDTO fromEntity(
            Emprestimo emprestimo
    ) {

        Usuario usuario = emprestimo.getUsuario();
        Exemplar exemplar = emprestimo.getExemplar();

        return new EmprestimoRespostaDTO(

                emprestimo.getId(),

                usuario != null
                        ? usuario.getIdUsuario()
                        : null,

                usuario != null
                        ? usuario.getNome()
                        : "Titular Anonimizado",

                exemplar.getId(),
                exemplar.getLivro().getTitulo(),

                emprestimo.getDataPrevisaoDevolucao(),

                emprestimo.getStatusEfetivo()
        );
    }
}