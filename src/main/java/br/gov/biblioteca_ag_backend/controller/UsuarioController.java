package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.usuario.*;
import br.gov.biblioteca_ag_backend.enums.TipoUsuario;

import br.gov.biblioteca_ag_backend.service.UsuarioService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final RequestValidator requestValidator;

    public UsuarioController(
            UsuarioService usuarioService,
            RequestValidator requestValidator
    ) {
        this.usuarioService = usuarioService;
        this.requestValidator = requestValidator;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Page<UsuarioRespostaDTO>> listarTodos(

            @PageableDefault(size = 10, sort = "idUsuario")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                usuarioService.listarTodos(pageable)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<UsuarioResumoDTO> buscarPorId(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                usuarioService.buscarPorId(id)
        );
    }

    @GetMapping("/buscar")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Page<UsuarioRespostaDTO>> buscarPorNome(

            @RequestParam("nome")
            String nome,

            @PageableDefault(size = 10, sort = "idUsuario")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                usuarioService.buscarPorNome(
                        nome,
                        pageable
                )
        );
    }

    @GetMapping("/tipo/{tipoUsuario}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Page<UsuarioRespostaDTO>> buscarPorTipo(

            @PathVariable("tipoUsuario")
            TipoUsuario tipoUsuario,

            @PageableDefault(size = 10, sort = "idUsuario")
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                usuarioService.buscarPorTipo(
                        tipoUsuario,
                        pageable
                )
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<UsuarioRespostaDTO> cadastrar(
            @RequestBody CriarUsuarioDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuarioService.cadastrar(dto));
    }

    @PostMapping("/administrativo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioRespostaDTO> cadastrarComTipo(

            @RequestBody CriarUsuarioDTO dto,

            @RequestParam("tipoUsuario")
            TipoUsuario tipoUsuario

    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuarioService.cadastrarComTipo(
                        dto,
                        tipoUsuario
                ));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<UsuarioRespostaDTO> atualizarCompleto(

            @PathVariable("id") Long id,

            @RequestBody AtualizarUsuarioCompletoDTO dto

    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                usuarioService.atualizarCompleto(id, dto)
        );
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<UsuarioRespostaDTO> atualizar(

            @PathVariable("id") Long id,

            @RequestBody AtualizarUsuarioDTO dto

    ) {

        requestValidator.validar(dto);

        return ResponseEntity.ok(
                usuarioService.atualizar(id, dto)
        );
    }

    @PatchMapping("/senha")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> alterarSenha(
            @RequestBody AlterarSenhaDTO dto
    ) {

        requestValidator.validar(dto);

        usuarioService.alterarSenha(
                dto.senhaAtual(),
                dto.novaSenha()
        );

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<Void> deletar(
            @PathVariable("id") Long id
    ) {

        usuarioService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}