package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.livro.AtualizarLivroDTO;
import br.gov.biblioteca_ag_backend.dto.livro.CriarLivroDTO;
import br.gov.biblioteca_ag_backend.dto.livro.LivroRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.livro.LivroResumoDTO;

import br.gov.biblioteca_ag_backend.service.LivroService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/livros")
public class LivroController {

    private final LivroService livroService;
    private final RequestValidator requestValidator;

    public LivroController(
            LivroService livroService,
            RequestValidator requestValidator
    ) {

        this.livroService = livroService;
        this.requestValidator = requestValidator;
    }

    @GetMapping("/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<LivroResumoDTO> procurarPorId(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                livroService.buscarPorId(id)
        );
    }

    @GetMapping
    @PreAuthorize("permitAll()")
    public ResponseEntity<Page<LivroRespostaDTO>> listarTodos(

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                livroService.listarTodos(pageable)
        );
    }

    @GetMapping("/buscar")
    @PreAuthorize("permitAll()")
    public ResponseEntity<Page<LivroRespostaDTO>> buscar(

            @RequestParam(required = false)
            String titulo,

            @RequestParam(required = false)
            String autor,

            @RequestParam(required = false)
            Long categoriaId,

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                livroService.buscar(
                        titulo,
                        autor,
                        categoriaId,
                        pageable
                )
        );
    }

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<LivroRespostaDTO> cadastrar(

            @RequestPart(value = "capa", required = false)
            MultipartFile capa,

            @RequestPart("dados")
            CriarLivroDTO dto

    ) {

        requestValidator.validar(dto, capa, true, "capa");

        LivroRespostaDTO resposta =
                livroService.cadastrar(dto, capa);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resposta);
    }

    @PutMapping(
            value = "/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<LivroRespostaDTO> atualizarCompleto(

            @PathVariable Long id,

            @RequestPart("dados")
            CriarLivroDTO dto,

            @RequestPart(value = "capa", required = false)
            MultipartFile capa

    ) {

        requestValidator.validar(dto, capa, false, "capa");

        LivroRespostaDTO resposta =
                livroService.atualizarCompleto(
                        id,
                        dto,
                        capa
                );

        return ResponseEntity.ok(resposta);
    }

    @PatchMapping(
            value = "/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<LivroRespostaDTO> atualizar(

            @PathVariable Long id,

            @RequestPart(value = "dados", required = false)
            AtualizarLivroDTO dto,

            @RequestPart(value = "capa", required = false)
            MultipartFile capa

    ) {

        if (dto != null) {
            requestValidator.validar(dto);
        }

        LivroRespostaDTO resposta =
                livroService.atualizar(id, dto, capa);

        return ResponseEntity.ok(resposta);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id
    ) {

        livroService.deletar(id);

        return ResponseEntity.noContent().build();
    }
}