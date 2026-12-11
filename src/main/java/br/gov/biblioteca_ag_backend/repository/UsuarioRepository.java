package br.gov.biblioteca_ag_backend.repository;

import br.gov.biblioteca_ag_backend.enums.TipoUsuario;
import br.gov.biblioteca_ag_backend.model.Usuario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    List<Usuario> findByNomeStartingWith(String nome);

    List<Usuario> findByAtivoTrue();

    Page<Usuario> findByAtivoTrue(
            Pageable pageable
    );

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdUsuarioNot(
            String email,
            Long idUsuario
    );

    List<Usuario> findByAtivoTrueAndNomeStartingWithIgnoreCase(
            String nome
    );

    Page<Usuario> findByAtivoTrueAndNomeStartingWithIgnoreCase(
            String nome,
            Pageable pageable
    );

    List<Usuario> findByAtivoTrueAndTipoUsuario(
            TipoUsuario tipoUsuario
    );

    Page<Usuario> findByAtivoTrueAndTipoUsuario(
            TipoUsuario tipoUsuario,
            Pageable pageable
    );

    boolean existsByTipoUsuario(TipoUsuario tipoUsuario);
}