package br.gov.biblioteca_ag_backend.repository;

import br.gov.biblioteca_ag_backend.enums.StatusReserva;
import br.gov.biblioteca_ag_backend.model.Reserva;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByUsuarioIdUsuario(Long idUsuario);

    boolean existsByUsuario_IdUsuario(Long idUsuario);

    List<Reserva> findByLivro_Id(Long idLivro);

    List<Reserva> findByStatus(StatusReserva statusReserva);

    long countByStatusAndUsuario_IdUsuario(
            StatusReserva statusReserva,
            Long idUsuario
    );

    boolean existsByUsuario_IdUsuarioAndLivro_IdAndStatus(
            Long usuarioId,
            Long livroId,
            StatusReserva status
    );

    boolean existsByLivro_Id(Long livroId);

    @Query(
            value = """
                    SELECT r FROM Reserva r
                    WHERE (:idUsuario IS NULL
                        OR r.usuario.idUsuario = :idUsuario)
                      AND (:idLivro IS NULL
                        OR r.livro.id = :idLivro)
                      AND (:status IS NULL
                        OR r.status = :status)
                    """,

            countQuery = """
                    SELECT COUNT(r) FROM Reserva r
                    WHERE (:idUsuario IS NULL
                        OR r.usuario.idUsuario = :idUsuario)
                      AND (:idLivro IS NULL
                        OR r.livro.id = :idLivro)
                      AND (:status IS NULL
                        OR r.status = :status)
                    """
    )
    Page<Reserva> buscarComFiltros(
            @Param("idUsuario") Long idUsuario,
            @Param("idLivro") Long idLivro,
            @Param("status") StatusReserva status,
            Pageable pageable
    );

    long countByStatusAndUsuario_IdUsuarioAndDataReservaAfter(
            StatusReserva status,
            Long idUsuario,
            LocalDateTime dataReserva
    );

    boolean existsByUsuario_IdUsuarioAndLivro_IdAndStatusAndDataReservaAfter(
            Long idUsuario,
            Long idLivro,
            StatusReserva status,
            LocalDateTime dataReserva
    );

    long countByLivro_IdAndStatusAndDataReservaAfter(
            Long idLivro,
            StatusReserva status,
            LocalDateTime dataReserva
    );

    List<Reserva> findByStatusAndDataReservaLessThanEqual(
            StatusReserva status,
            LocalDateTime dataReserva
    );

    boolean existsByLivro_IdAndStatusAndUsuario_IdUsuarioNotAndDataReservaAfter(
            Long idLivro,
            StatusReserva status,
            Long idUsuario,
            LocalDateTime dataReserva
    );
}