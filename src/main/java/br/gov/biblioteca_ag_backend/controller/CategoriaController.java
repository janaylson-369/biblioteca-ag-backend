package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.categoria.CategoriaRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.categoria.CategoriaResumoDTO;
import br.gov.biblioteca_ag_backend.dto.categoria.CriarCategoriaDTO;

import br.gov.biblioteca_ag_backend.service.CategoriaService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final RequestValidator requestValidator;

    public CategoriaController(
            CategoriaService categoriaService,
            RequestValidator requestValidator
    ) {
        this.categoriaService = categoriaService;
        this.requestValidator = requestValidator;
    }

    @GetMapping("/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<CategoriaResumoDTO> buscarPorId(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                categoriaService.buscarPorId(id)
        );
    }

    @GetMapping
    @PreAuthorize("permitAll()")
    public ResponseEntity<Page<CategoriaRespostaDTO>> listarTodos(

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                categoriaService.listarTodos(pageable)
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<CategoriaRespostaDTO> cadastrar(
            @RequestBody CriarCategoriaDTO dto
    ) {

        requestValidator.validar(dto);

        CategoriaRespostaDTO response =
                categoriaService.cadastrar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<CategoriaRespostaDTO> atualizar(

            @PathVariable("id") Long id,

            @RequestBody CriarCategoriaDTO dto

    ) {

        requestValidator.validar(dto);

        CategoriaRespostaDTO response =
                categoriaService.atualizar(id, dto);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Void> deletar(
            @PathVariable("id") Long id
    ) {

        categoriaService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}