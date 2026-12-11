package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.exemplar.AtualizarExemplarDTO;
import br.gov.biblioteca_ag_backend.dto.exemplar.CriarExemplarDTO;
import br.gov.biblioteca_ag_backend.dto.exemplar.ExemplarRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.exemplar.ExemplarResumoDTO;

import br.gov.biblioteca_ag_backend.enums.StatusExemplar;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;

import br.gov.biblioteca_ag_backend.model.Exemplar;
import br.gov.biblioteca_ag_backend.model.Livro;

import br.gov.biblioteca_ag_backend.repository.ExemplarRepository;
import br.gov.biblioteca_ag_backend.repository.LivroRepository;

import br.gov.biblioteca_ag_backend.validation.PaginacaoValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class ExemplarService {

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of(
                    "id",
                    "nTombamento",
                    "localizacaoEstante",
                    "status"
            );

    private final ExemplarRepository exemplarRepository;
    private final LivroRepository livroRepository;

    public ExemplarService(
            ExemplarRepository exemplarRepository,
            LivroRepository livroRepository
    ) {
        this.exemplarRepository = exemplarRepository;
        this.livroRepository = livroRepository;
    }

    @Transactional
    public ExemplarRespostaDTO cadastrar(
            CriarExemplarDTO dto
    ) {

        Livro livro = obterLivro(dto.id_livro());

        validarTombamento(dto.nTombamento(), null);

        Exemplar exemplar = new Exemplar();

        exemplar.setLivro(livro);
        exemplar.setStatus(StatusExemplar.DISPONIVEL);
        exemplar.setLocalizacaoEstante(dto.localizacaoEstante());
        exemplar.setNTombamento(dto.nTombamento());

        Exemplar salvo = exemplarRepository.save(exemplar);

        return ExemplarRespostaDTO.fromEntity(salvo);
    }

    @Transactional(readOnly = true)
    public Page<ExemplarRespostaDTO> listarTodos(
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return exemplarRepository.findAll(paginacao)
                .map(ExemplarRespostaDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public ExemplarResumoDTO buscarPorId(Long id) {

        Exemplar exemplar = obterExemplar(id);

        return ExemplarResumoDTO.fromEntity(exemplar);
    }

    @Transactional(readOnly = true)
    public ExemplarResumoDTO buscarPorTombamento(
            String nTombamento
    ) {

        Exemplar exemplar = exemplarRepository
                .buscarPorTombamento(nTombamento)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "nTombamento",
                        "Exemplar com tombamento "
                                + nTombamento
                                + " não encontrado."
                ));

        return ExemplarResumoDTO.fromEntity(exemplar);
    }

    @Transactional(readOnly = true)
    public Page<ExemplarRespostaDTO> buscarPorLivroId(
            Long idLivro,
            Pageable pageable
    ) {

        if (!livroRepository.existsById(idLivro)) {

            throw new ResourceNotFoundException(
                    "id livro",
                    String.format(
                            "Livro de id %d inexistente.",
                            idLivro
                    )
            );
        }

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return exemplarRepository
                .findByLivro_Id(idLivro, paginacao)
                .map(ExemplarRespostaDTO::fromEntity);
    }

    @Transactional
    public ExemplarResumoDTO atualizar(
            Long id,
            AtualizarExemplarDTO dto
    ) {

        Exemplar exemplar = obterExemplar(id);

        if (dto.id_livro() != null) {

            Livro livro = obterLivro(dto.id_livro());

            exemplar.setLivro(livro);
        }

        if (dto.nTombamento() != null) {

            validarTombamento(dto.nTombamento(), id);

            exemplar.setNTombamento(dto.nTombamento());
        }

        if (dto.localizacaoEstante() != null) {

            exemplar.setLocalizacaoEstante(
                    dto.localizacaoEstante()
            );
        }

        if (dto.status() != null) {

            validarAlteracaoStatus(
                    exemplar,
                    dto.status()
            );

            exemplar.setStatus(dto.status());
        }

        return ExemplarResumoDTO.fromEntity(exemplar);
    }

    @Transactional
    public void excluir(Long id) {

        Exemplar exemplar = obterExemplar(id);

        exemplarRepository.delete(exemplar);
    }

    // ==================================================
    // BUSCA DE ENTIDADES
    // ==================================================

    private Exemplar obterExemplar(Long id) {

        return exemplarRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id exemplar",
                        String.format(
                                "Exemplar de id %d inexistente.",
                                id
                        )
                ));
    }

    private Livro obterLivro(Long id) {

        return livroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id livro",
                        String.format(
                                "Livro de id %d inexistente.",
                                id
                        )
                ));
    }

    // ==================================================
    // VALIDAÇÕES
    // ==================================================

    private void validarTombamento(
            String nTombamento,
            Long idExemplar
    ) {

        if (nTombamento == null || nTombamento.isBlank()) {

            throw new RequestValidationException(
                    "nTombamento",
                    "O número de tombamento é obrigatório."
            );
        }

        boolean existe;

        if (idExemplar == null) {

            existe = exemplarRepository
                    .existeTombamento(nTombamento);

        } else {

            existe = exemplarRepository
                    .existeTombamentoEmOutroExemplar(
                            nTombamento,
                            idExemplar
                    );
        }

        if (existe) {

            throw new ResourceAlreadyExistsException(
                    "nTombamento",
                    "Já existe um exemplar com o tombamento "
                            + nTombamento
                            + "."
            );
        }
    }

    private void validarAlteracaoStatus(
            Exemplar exemplar,
            StatusExemplar novoStatus
    ) {

        if (exemplar.getStatus() == StatusExemplar.EMPRESTADO) {

            throw new RequestValidationException(
                    "status",
                    "Não é possível alterar manualmente o status "
                            + "de um exemplar emprestado."
            );
        }

        if (novoStatus != StatusExemplar.DISPONIVEL
                && novoStatus != StatusExemplar.MANUTENCAO
                && novoStatus != StatusExemplar.EXTRAVIADO) {

            throw new RequestValidationException(
                    "status",
                    "O status informado não pode ser definido manualmente."
            );
        }
    }
}