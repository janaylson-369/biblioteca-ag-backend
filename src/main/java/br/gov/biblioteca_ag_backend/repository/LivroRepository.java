package br.gov.biblioteca_ag_backend.repository;

import br.gov.biblioteca_ag_backend.model.Livro;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LivroRepository extends JpaRepository<Livro, Long> {

    List<Livro> findByAutores_Id(Long idAutor);

    List<Livro> findByCategoria_Id(Long idCategoria);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    @Query(
            value = """
                    SELECT DISTINCT l
                    FROM Livro l
                    LEFT JOIN l.autores a
                    LEFT JOIN l.categoria c
                    WHERE (:titulo = ''
                        OR LOWER(l.titulo) LIKE LOWER(CONCAT('%', :titulo, '%')))
                    AND (:autor = ''
                        OR LOWER(a.nome) LIKE LOWER(CONCAT('%', :autor, '%')))
                    AND (:categoriaId IS NULL
                        OR c.id = :categoriaId)
                    """,

            countQuery = """
                    SELECT COUNT(DISTINCT l.id)
                    FROM Livro l
                    LEFT JOIN l.autores a
                    LEFT JOIN l.categoria c
                    WHERE (:titulo = ''
                        OR LOWER(l.titulo) LIKE LOWER(CONCAT('%', :titulo, '%')))
                    AND (:autor = ''
                        OR LOWER(a.nome) LIKE LOWER(CONCAT('%', :autor, '%')))
                    AND (:categoriaId IS NULL
                        OR c.id = :categoriaId)
                    """
    )
    Page<Livro> buscarComFiltros(
            @Param("titulo") String titulo,
            @Param("autor") String autor,
            @Param("categoriaId") Long categoriaId,
            Pageable pageable
    );
}