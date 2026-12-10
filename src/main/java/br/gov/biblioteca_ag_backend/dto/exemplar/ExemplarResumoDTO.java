package br.gov.biblioteca_ag_backend.dto.exemplar;

import br.gov.biblioteca_ag_backend.enums.StatusExemplar;
import br.gov.biblioteca_ag_backend.model.Exemplar;

public record ExemplarResumoDTO(

        Long id,
        Long id_livro,
        String titulo,
        String localizacaoEstante,
        String nTombamento,
        StatusExemplar status

) {

    public static ExemplarResumoDTO fromEntity(Exemplar exemplar) {

        return new ExemplarResumoDTO(
                exemplar.getId(),
                exemplar.getLivro().getId(),
                exemplar.getLivro().getTitulo(),
                exemplar.getLocalizacaoEstante(),
                exemplar.getNTombamento(),
                exemplar.getStatus()
        );
    }
}