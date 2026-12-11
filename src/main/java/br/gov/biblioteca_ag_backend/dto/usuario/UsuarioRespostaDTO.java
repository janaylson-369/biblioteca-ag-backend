package br.gov.biblioteca_ag_backend.dto.usuario;

import br.gov.biblioteca_ag_backend.enums.TipoUsuario;
import br.gov.biblioteca_ag_backend.model.Usuario;

import java.time.LocalDateTime;

public record UsuarioRespostaDTO(

        Long id,
        String nome,
        String telefone,
        String email,
        boolean ativo,
        LocalDateTime aceitePrivacidadeEm,
        String versaoPoliticaAceita,
        LocalDateTime ultimoAcessoEm,
        LocalDateTime anonimizadoEm,
        TipoUsuario tipoUsuario

) {

    public static UsuarioRespostaDTO fromEntity(Usuario usuario) {

        return new UsuarioRespostaDTO(
                usuario.getIdUsuario(),
                usuario.getNome(),
                usuario.getTelefone(),
                usuario.getEmail(),
                usuario.isAtivo(),
                usuario.getAceitePrivacidadeEm(),
                usuario.getVersaoPoliticaAceita(),
                usuario.getUltimoAcessoEm(),
                usuario.getAnonimizadoEm(),
                usuario.getTipoUsuario()
        );
    }
}