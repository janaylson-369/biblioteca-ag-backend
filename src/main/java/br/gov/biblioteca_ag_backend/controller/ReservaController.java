package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.reserva.CriarReservaDTO;
import br.gov.biblioteca_ag_backend.dto.reserva.ReservaCompletoDTO;
import br.gov.biblioteca_ag_backend.dto.reserva.ReservaRespostaDTO;

import br.gov.biblioteca_ag_backend.enums.StatusReserva;

import br.gov.biblioteca_ag_backend.service.ReservaService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reservas")
public class ReservaController {

    private final ReservaService reservaService;
    private final RequestValidator requestValidator;

    public ReservaController(
            ReservaService reservaService,
            RequestValidator requestValidator
    ) {

        this.reservaService = reservaService;
        this.requestValidator = requestValidator;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<Page<ReservaRespostaDTO>> listarTodos(

            @RequestParam(
                    value = "id_usuario",
                    required = false
            )
            Long idUsuario,

            @RequestParam(
                    value = "id_livro",
                    required = false
            )
            Long idLivro,

            @RequestParam(
                    value = "status",
                    required = false
            )
            StatusReserva status,

            @PageableDefault(
                    size = 10,
                    sort = "dataReserva",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable

    ) {

        return ResponseEntity.ok(
                reservaService.buscar(
                        idUsuario,
                        idLivro,
                        status,
                        pageable
                )
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<ReservaCompletoDTO> buscarPorId(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                reservaService.buscarPorId(id)
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<ReservaRespostaDTO> cadastrar(
            @RequestBody CriarReservaDTO dto
    ) {

        requestValidator.validar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(reservaService.cadastrar(dto));
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public ResponseEntity<ReservaRespostaDTO> cancelar(
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                reservaService.cancelar(id)
        );
    }
}