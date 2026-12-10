package br.gov.biblioteca_ag_backend.dto.dadosLeitor;

import br.gov.biblioteca_ag_backend.model.DadosLeitor;
import br.gov.biblioteca_ag_backend.model.Usuario;

public record DadosLeitorCompletoDTO(

        Long id_usuario,
        String nome,
        String telefone,
        String email,
        DadosLeitorResumoDTO dadosLeitor

) {

    public static DadosLeitorCompletoDTO fromEntity(
            Usuario usuario,
            DadosLeitor dadosLeitor
    ) {

        return new DadosLeitorCompletoDTO(
                usuario.getIdUsuario(),
                usuario.getNome(),
                usuario.getTelefone(),
                usuario.getEmail(),
                DadosLeitorResumoDTO.fromEntity(dadosLeitor)
        );
    }
}