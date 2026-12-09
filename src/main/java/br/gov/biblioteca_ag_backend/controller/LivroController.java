package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.livro.AtualizarLivroDTO;
import br.gov.biblioteca_ag_backend.dto.livro.CriarLivroDTO;
import br.gov.biblioteca_ag_backend.dto.livro.LivroRespostaDTO;
import br.gov.biblioteca_ag_backend.dto.livro.LivroResumoDTO;
import br.gov.biblioteca_ag_backend.service.LivroService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/livros")
public class LivroController {

    private final LivroService livroService;
    private final RequestValidator requestValidator;

    public LivroController(LivroService livroService, RequestValidator requestValidator) {
        this.livroService = livroService;
        this.requestValidator = requestValidator;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<LivroResumoDTO> procurarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(livroService.buscarPorId(id));
    }

    @GetMapping()
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<List<LivroRespostaDTO>> listarTodos() {
        return ResponseEntity.ok(livroService.listarTodos());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<LivroRespostaDTO> cadastrar(
            @RequestPart(value = "capa", required = false) MultipartFile capa,
            @RequestPart("dados") CriarLivroDTO dto) {

        requestValidator.validar(dto ,capa, true, "capa");

        LivroRespostaDTO response = livroService.cadastrar(dto, capa);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<LivroRespostaDTO> atualizarCompleto(
            @PathVariable Long id,
            @RequestPart("dados") CriarLivroDTO dto,
            @RequestPart(value = "capa", required = false) MultipartFile capa) {

        requestValidator.validar(dto, capa, true, "capa");

        LivroRespostaDTO response = livroService.atualizarCompleto(id, dto, capa);
        return ResponseEntity.ok(response);
    }

    @PatchMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<LivroRespostaDTO> atualizar(
            @PathVariable Long id,
            @RequestPart("dados") AtualizarLivroDTO dto,
            @RequestPart(value = "capa", required = false) MultipartFile capa) {
        requestValidator.validar(dto);

        LivroRespostaDTO resposta = livroService.atualizar(id, dto, capa);

        return ResponseEntity.ok(resposta);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        livroService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
