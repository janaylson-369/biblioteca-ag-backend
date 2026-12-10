package br.gov.biblioteca_ag_backend.repository;

import br.gov.biblioteca_ag_backend.enums.StatusExemplar;
import br.gov.biblioteca_ag_backend.model.Exemplar;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExemplarRepository extends JpaRepository<Exemplar, Long> {

    List<Exemplar> findByLivro_Id(Long idLivro);

    Page<Exemplar> findByLivro_Id(
            Long idLivro,
            Pageable pageable
    );

    List<Exemplar> findByStatus(StatusExemplar status);

    List<Exemplar> findByLivro_IdAndStatus(
            Long idLivro,
            StatusExemplar status
    );

    long countByLivro_IdAndStatus(
            Long idLivro,
            StatusExemplar status
    );

    boolean existsByLivro_IdAndStatus(
            Long idLivro,
            StatusExemplar status
    );

    @Query("""
        SELECT e
        FROM Exemplar e
        WHERE e.nTombamento = :nTombamento
        """)
    Optional<Exemplar> buscarPorTombamento(
            @Param("nTombamento") String nTombamento
    );

    @Query("""
        SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END
        FROM Exemplar e
        WHERE e.nTombamento = :nTombamento
        """)
    boolean existeTombamento(
            @Param("nTombamento") String nTombamento
    );

    @Query("""
        SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END
        FROM Exemplar e
        WHERE e.nTombamento = :nTombamento
        AND e.id <> :id
        """)
    boolean existeTombamentoEmOutroExemplar(
            @Param("nTombamento") String nTombamento,
            @Param("id") Long id
    );
}