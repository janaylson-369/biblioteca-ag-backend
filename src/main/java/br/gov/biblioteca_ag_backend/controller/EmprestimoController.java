package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.emprestimo.CriarEmprestimoComReservaDTO;
import br.gov.biblioteca_ag_backend.dto.emprestimo.CriarEmprestimoDTO;
import br.gov.biblioteca_ag_backend.dto.emprestimo.EmprestimoCompletoDTO;
import br.gov.biblioteca_ag_backend.dto.emprestimo.EmprestimoRespostaDTO;

import br.gov.biblioteca_ag_backend.service.EmprestimoService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/emprestimos")
public class EmprestimoController {

    private final EmprestimoService emprestimoService;
    private final RequestValidator requestValidator;

    public EmprestimoController(
            EmprestimoService emprestimoService,
            RequestValidator requestValidator
    ) {
        this.emprestimoService = emprestimoService;
        this.requestValidator = requestValidator;
    }

    // ==================================================
    // CONSULTAS
    // ==================================================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<EmprestimoRespostaDTO>> listarTodos(
            @PageableDefault(size = 10, sort = "id")
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                emprestimoService.listarTodos(pageable)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<EmprestimoCompletoDTO> buscarPorId(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                emprestimoService.buscarPorId(id)
        );
    }

    @GetMapping("/usuario/{idUsuario}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<EmprestimoCompletoDTO>> listarPorUsuario(
            @PathVariable("idUsuario") Long idUsuario,

            @PageableDefault(size = 10, sort = "id")
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                emprestimoService.listarPorUsuario(idUsuario, pageable)
        );
    }

    @GetMapping("/emandamento")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<EmprestimoCompletoDTO>> listarEmAndamento(
            @PageableDefault(size = 10, sort = "id")
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                emprestimoService.listarEmAndamento(pageable)
        );
    }

    @GetMapping("/atrasados")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<EmprestimoCompletoDTO>> listarAtrasados(
            @PageableDefault(size = 10, sort = "id")
            Pageable pageable
    ) {

        return ResponseEntity.ok(
                emprestimoService.listarAtrasados(pageable)
        );
    }

    @GetMapping("/exemplar/{idExemplar}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<EmprestimoCompletoDTO> buscarAtivoPorExemplar(
            @PathVariable("idExemplar") Long idExemplar
    ) {

        return ResponseEntity.ok(
                emprestimoService.buscarAtivoPorExemplar(idExemplar)
        );
    }

    @GetMapping("/tombamento/{nTombamento}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<EmprestimoCompletoDTO> buscarAtivoPorTombamento(
            @PathVariable("nTombamento") String nTombamento
    ) {

        return ResponseEntity.ok(
                emprestimoService.buscarAtivoPorTombamento(nTombamento)
        );
    }

    // ==================================================
    // CADASTRO
    // ==================================================

    @PostMapping("/cadastrarsemreserva")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<EmprestimoCompletoDTO> cadastrarSemReserva(
            @RequestBody CriarEmprestimoDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        emprestimoService.cadastrarSemReserva(dto)
                );
    }

    @PostMapping("/cadastrarcomreserva")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<EmprestimoCompletoDTO> cadastrarComReserva(
            @RequestBody CriarEmprestimoComReservaDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        emprestimoService.cadastrarComReserva(dto)
                );
    }

    // ==================================================
    // DEVOLUÇÃO
    // ==================================================

    @PostMapping("/finalizar/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public ResponseEntity<EmprestimoCompletoDTO> finalizarEmprestimo(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                emprestimoService.devolver(id)
        );
    }

    // ==================================================
    // RENOVAÇÃO
    // ==================================================

    @PostMapping("/renovar/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<EmprestimoCompletoDTO> renovarEmprestimo(
            @PathVariable("id") Long id,
            @RequestParam("diasAdicionais") Long diasAdicionais
    ) {

        return ResponseEntity.ok(
                emprestimoService.renovar(
                        id,
                        diasAdicionais
                )
        );
    }
}
