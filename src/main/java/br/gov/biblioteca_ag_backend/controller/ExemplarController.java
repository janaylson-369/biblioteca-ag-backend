package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.exemplar.AtualizarExemplarDTO;
import br.gov.biblioteca_ag_backend.dto.exemplar.CriarExemplarDTO;
import br.gov.biblioteca_ag_backend.dto.exemplar.ExemplarRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.exemplar.ExemplarResumoDTO;

import br.gov.biblioteca_ag_backend.service.ExemplarService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/exemplares")
public class ExemplarController {

    private final ExemplarService exemplarService;
    private final RequestValidator requestValidator;

    public ExemplarController(
            ExemplarService exemplarService,
            RequestValidator requestValidator
    ) {
        this.exemplarService = exemplarService;
        this.requestValidator = requestValidator;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<ExemplarRespostaDTO>> listarTodos(

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                exemplarService.listarTodos(pageable)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<ExemplarResumoDTO> buscarPorId(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                exemplarService.buscarPorId(id)
        );
    }

    @GetMapping("/livro/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<ExemplarRespostaDTO>> buscarPorLivroId(

            @PathVariable("id") Long id,

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                exemplarService.buscarPorLivroId(
                        id,
                        pageable
                )
        );
    }

    @GetMapping("/tombamento/{nTombamento}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<ExemplarResumoDTO> buscarPorTombamento(
            @PathVariable("nTombamento") String nTombamento
    ) {

        return ResponseEntity.ok(
                exemplarService.buscarPorTombamento(nTombamento)
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<ExemplarRespostaDTO> cadastrar(
            @RequestBody CriarExemplarDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(exemplarService.cadastrar(dto));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<ExemplarResumoDTO> atualizar(

            @PathVariable("id") Long id,

            @RequestBody AtualizarExemplarDTO dto

    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                exemplarService.atualizar(id, dto)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Void> deletar(
            @PathVariable("id") Long id
    ) {

        exemplarService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}