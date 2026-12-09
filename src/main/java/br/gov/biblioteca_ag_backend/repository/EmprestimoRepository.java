package br.gov.biblioteca_ag_backend.repository;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;
import br.gov.biblioteca_ag_backend.model.Emprestimo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {
    List<Emprestimo> findByExemplarId(Long idExemplar);

    List<Emprestimo> findByUsuarioIdUsuario(Long idUsuario);

    List<Emprestimo> findByStatus(StatusEmprestimo statusEmprestimo);
}
