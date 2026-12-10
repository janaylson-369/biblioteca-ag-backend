package br.gov.biblioteca_ag_backend.repository;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;
import br.gov.biblioteca_ag_backend.model.Emprestimo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmprestimoRepository
        extends JpaRepository<Emprestimo, Long> {

    List<Emprestimo> findByExemplarId(Long idExemplar);

    List<Emprestimo> findByUsuarioIdUsuario(Long idUsuario);

    Page<Emprestimo> findByUsuarioIdUsuario(
            Long idUsuario,
            Pageable pageable
    );

    List<Emprestimo> findByStatus(
            StatusEmprestimo statusEmprestimo
    );

    boolean existsByUsuario_IdUsuario(Long idUsuario);

    boolean existsByExemplar_Id(Long idExemplar);

    boolean existsByUsuario_IdUsuarioAndExemplar_Livro_IdAndStatus(
            Long idUsuario,
            Long idLivro,
            StatusEmprestimo statusEmprestimo
    );

    boolean existsByExemplar_Livro_Id(Long livroId);

    long countByUsuario_IdUsuarioAndStatus(
            Long idUsuario,
            StatusEmprestimo status
    );

    List<Emprestimo> findByStatusAndDataPrevisaoDevolucaoBefore(
            StatusEmprestimo statusEmprestimo,
            LocalDateTime data
    );

    boolean existsByUsuario_IdUsuarioAndExemplar_Livro_IdAndStatusIn(
            Long idUsuario,
            Long idLivro,
            Collection<StatusEmprestimo> status
    );

    @Query("""
            SELECT CASE WHEN COUNT(e) > 0
                        THEN true ELSE false END
            FROM Emprestimo e
            WHERE e.usuario.idUsuario = :idUsuario
              AND (
                  e.status = br.gov.biblioteca_ag_backend.enums.StatusEmprestimo.ATRASADO
                  OR (
                      e.status = br.gov.biblioteca_ag_backend.enums.StatusEmprestimo.EM_ANDAMENTO
                      AND e.dataPrevisaoDevolucao < :agora
                  )
              )
            """)
    boolean existeEmprestimoAtrasado(
            @Param("idUsuario") Long idUsuario,
            @Param("agora") LocalDateTime agora
    );

    long countByUsuario_IdUsuarioAndStatusIn(
            Long idUsuario,
            Collection<StatusEmprestimo> status
    );

    Optional<Emprestimo> findByExemplar_IdAndStatusIn(
            Long idExemplar,
            Collection<StatusEmprestimo> status
    );

    @Query("""
        SELECT e FROM Emprestimo e
        WHERE e.exemplar.nTombamento = :nTombamento
          AND e.status IN :status
        """)
    Optional<Emprestimo> buscarAtivoPorTombamento(
            @Param("nTombamento") String nTombamento,
            @Param("status") Collection<StatusEmprestimo> status
    );

    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
        UPDATE Emprestimo e
        SET e.status = :novoStatus
        WHERE e.status = :statusAtual
          AND e.dataPrevisaoDevolucao < :agora
        """)
    int atualizarStatusAtrasados(
            @Param("statusAtual") StatusEmprestimo statusAtual,
            @Param("novoStatus") StatusEmprestimo novoStatus,
            @Param("agora") LocalDateTime agora
    );

    // ==================================================
    // CONSULTAS PAGINADAS
    // ==================================================

    @Query(
            value = """
                    SELECT e FROM Emprestimo e
                    WHERE (:idUsuario IS NULL
                        OR e.usuario.idUsuario = :idUsuario)
                      AND e.status IN :status
                    """,
            countQuery = """
                    SELECT COUNT(e) FROM Emprestimo e
                    WHERE (:idUsuario IS NULL
                        OR e.usuario.idUsuario = :idUsuario)
                      AND e.status IN :status
                    """
    )
    Page<Emprestimo> buscarAbertos(
            @Param("idUsuario") Long idUsuario,
            @Param("status") Collection<StatusEmprestimo> status,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT e FROM Emprestimo e
                    WHERE (:idUsuario IS NULL
                        OR e.usuario.idUsuario = :idUsuario)
                      AND (
                          e.status = br.gov.biblioteca_ag_backend.enums.StatusEmprestimo.ATRASADO
                          OR (
                              e.status = br.gov.biblioteca_ag_backend.enums.StatusEmprestimo.EM_ANDAMENTO
                              AND e.dataPrevisaoDevolucao < :agora
                          )
                      )
                    """,
            countQuery = """
                    SELECT COUNT(e) FROM Emprestimo e
                    WHERE (:idUsuario IS NULL
                        OR e.usuario.idUsuario = :idUsuario)
                      AND (
                          e.status = br.gov.biblioteca_ag_backend.enums.StatusEmprestimo.ATRASADO
                          OR (
                              e.status = br.gov.biblioteca_ag_backend.enums.StatusEmprestimo.EM_ANDAMENTO
                              AND e.dataPrevisaoDevolucao < :agora
                          )
                      )
                    """
    )
    Page<Emprestimo> buscarAtrasados(
            @Param("idUsuario") Long idUsuario,
            @Param("agora") LocalDateTime agora,
            Pageable pageable
    );
}
