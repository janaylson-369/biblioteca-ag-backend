package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.autor.AutorRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.autor.AutorResumoDTO;
import br.gov.biblioteca_ag_backend.dto.autor.CriarAutorDTO;

import br.gov.biblioteca_ag_backend.service.AutorService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/autores")
public class AutorController {

    private final AutorService autorService;
    private final RequestValidator requestValidator;

    public AutorController(
            AutorService autorService,
            RequestValidator requestValidator
    ) {

        this.autorService = autorService;
        this.requestValidator = requestValidator;
    }

    @GetMapping("/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<AutorResumoDTO> procurarPorId(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                autorService.buscarPorId(id)
        );
    }

    @GetMapping
    @PreAuthorize("permitAll()")
    public ResponseEntity<Page<AutorRespostaDTO>> listarTodos(

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                autorService.listarTodos(pageable)
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<AutorRespostaDTO> cadastrar(
            @RequestBody CriarAutorDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                autorService.cadastrar(dto)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<AutorRespostaDTO> atualizarCompleto(

            @PathVariable("id") Long id,

            @RequestBody CriarAutorDTO dto

    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                autorService.atualizarCompleto(id, dto)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Void> deletar(
            @PathVariable("id") Long id
    ) {

        autorService.excluir(id);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/livros")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<AutorResumoDTO> adicionarLivros(

            @PathVariable("id") Long id,

            @RequestBody List<Long> id_livros

    ) {

        return ResponseEntity.ok(
                autorService.adicionarLivros(
                        id,
                        id_livros
                )
        );
    }

    @DeleteMapping("/{id}/livros")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<AutorResumoDTO> removerLivros(

            @PathVariable("id") Long id,

            @RequestBody List<Long> id_livros

    ) {

        return ResponseEntity.ok(
                autorService.removerLivros(
                        id,
                        id_livros
                )
        );
    }
}