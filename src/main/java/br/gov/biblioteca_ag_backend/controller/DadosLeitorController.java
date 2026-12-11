package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.dadosLeitor.AtualizarDadosLeitorDTO;
import br.gov.biblioteca_ag_backend.dto.dadosLeitor.BloqueioLeitorDTO;
import br.gov.biblioteca_ag_backend.dto.dadosLeitor.CriarDadosLeitorDTO;
import br.gov.biblioteca_ag_backend.dto.dadosLeitor.DadosLeitorCompletoDTO;

import br.gov.biblioteca_ag_backend.service.DadosLeitorService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dadosleitor")
public class DadosLeitorController {

    private final DadosLeitorService dadosLeitorService;
    private final RequestValidator requestValidator;

    public DadosLeitorController(
            DadosLeitorService dadosLeitorService,
            RequestValidator requestValidator
    ) {
        this.dadosLeitorService = dadosLeitorService;
        this.requestValidator = requestValidator;
    }

    @GetMapping("/{id_usuario}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<DadosLeitorCompletoDTO> buscarPorId(
            @PathVariable("id_usuario") Long idUsuario
    ) {

        return ResponseEntity.ok(
                dadosLeitorService.buscarPorUsuarioId(idUsuario)
        );
    }

    @PostMapping("/{id_usuario}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<DadosLeitorCompletoDTO> cadastrar(
            @PathVariable("id_usuario") Long idUsuario,
            @RequestBody CriarDadosLeitorDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(dadosLeitorService.cadastrarDados(
                        idUsuario,
                        dto
                ));
    }

    @PatchMapping("/{id_usuario}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<DadosLeitorCompletoDTO> atualizar(
            @PathVariable("id_usuario") Long idUsuario,
            @RequestBody AtualizarDadosLeitorDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                dadosLeitorService.atualizar(idUsuario, dto)
        );
    }

    @PatchMapping("/{id_usuario}/bloqueio")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<DadosLeitorCompletoDTO> aplicarBloqueio(
            @PathVariable("id_usuario") Long idUsuario,
            @RequestBody BloqueioLeitorDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                dadosLeitorService.aplicarBloqueio(
                        idUsuario,
                        dto.motivo(),
                        dto.ate()
                )
        );
    }

    @DeleteMapping("/{id_usuario}/bloqueio")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<DadosLeitorCompletoDTO> removerBloqueio(
            @PathVariable("id_usuario") Long idUsuario
    ) {

        return ResponseEntity.ok(
                dadosLeitorService.removerBloqueio(idUsuario)
        );
    }
}