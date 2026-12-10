package br.gov.biblioteca_ag_backend.dto.usuario;

import br.gov.biblioteca_ag_backend.enums.TipoUsuario;
import br.gov.biblioteca_ag_backend.model.Usuario;

public record UsuarioResumoDTO(

        Long id,
        String nome,
        String telefone,
        String email,
        TipoUsuario tipoUsuario

) {

    public static UsuarioResumoDTO fromEntity(Usuario usuario) {

        return new UsuarioResumoDTO(
                usuario.getIdUsuario(),
                usuario.getNome(),
                usuario.getTelefone(),
                usuario.getEmail(),
                usuario.getTipoUsuario()
        );
    }
}