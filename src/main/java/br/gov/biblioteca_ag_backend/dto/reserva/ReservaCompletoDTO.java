package br.gov.biblioteca_ag_backend.dto.reserva;

import br.gov.biblioteca_ag_backend.dto.emprestimo.EmprestimoCurtoDTO;

import br.gov.biblioteca_ag_backend.enums.StatusReserva;

import br.gov.biblioteca_ag_backend.model.Emprestimo;
import br.gov.biblioteca_ag_backend.model.Livro;
import br.gov.biblioteca_ag_backend.model.Reserva;
import br.gov.biblioteca_ag_backend.model.Usuario;

import java.time.LocalDateTime;

public record ReservaCompletoDTO(

        Long id,

        Long id_usuario, String nome_usuario,

        Long id_livro, String titulo,

        LocalDateTime dataReserva, StatusReserva statusReserva,

        Long id_emprestimo, EmprestimoCurtoDTO emprestimo

) {

    public static ReservaCompletoDTO fromEntity(Reserva reserva) {

        Usuario usuario = reserva.getUsuario();
        Livro livro = reserva.getLivro();
        Emprestimo emprestimo = reserva.getEmprestimo();

        return new ReservaCompletoDTO(reserva.getId(),

                usuario != null ? usuario.getIdUsuario() : null,

                usuario != null ? usuario.getNome() : "Titular Anonimizado",

                livro.getId(), livro.getTitulo(),

                reserva.getDataReserva(), reserva.getStatus(),

                emprestimo != null ? emprestimo.getId() : null,

                emprestimo != null ? EmprestimoCurtoDTO.fromEntity(emprestimo) : null);
    }
}