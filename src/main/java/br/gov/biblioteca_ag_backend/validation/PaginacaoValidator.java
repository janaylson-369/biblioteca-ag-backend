package br.gov.biblioteca_ag_backend.validation;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PaginacaoValidator {

    private static final int TAMANHO_PADRAO = 10;
    private static final int TAMANHO_MAXIMO = 100;

    private PaginacaoValidator() {
    }

    public static Pageable validar(
            Pageable pageable,
            Set<String> camposPermitidos,
            String campoId
    ) {

        if (pageable == null || pageable.isUnpaged()) {

            return PageRequest.of(
                    0,
                    TAMANHO_PADRAO,
                    Sort.by(Sort.Direction.ASC, campoId)
            );
        }

        Sort ordenacao = pageable.getSort();

        for (Sort.Order order : ordenacao) {

            if (!camposPermitidos.contains(order.getProperty())) {

                throw new RequestValidationException(
                        "sort",
                        "Campo de ordenação inválido: "
                                + order.getProperty()
                );
            }
        }

        if (ordenacao.isUnsorted()) {

            ordenacao = Sort.by(
                    Sort.Direction.ASC,
                    campoId
            );

        } else if (ordenacao.getOrderFor(campoId) == null) {

            ordenacao = ordenacao.and(
                    Sort.by(Sort.Direction.ASC, campoId)
            );
        }

        return PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), TAMANHO_MAXIMO),
                ordenacao
        );
    }
}