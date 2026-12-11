package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.autenticacao.AutenticacaoDTO;
import br.gov.biblioteca_ag_backend.dto.autenticacao.TokenDTO;
import br.gov.biblioteca_ag_backend.service.AutenticacaoService;
import br.gov.biblioteca_ag_backend.service.LoginRateLimitService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AutenticacaoService autenticacaoService;
    private final LoginRateLimitService loginRateLimitService;
    private final RequestValidator requestValidator;

    public AuthController(
            AutenticacaoService autenticacaoService,
            LoginRateLimitService loginRateLimitService,
            RequestValidator requestValidator
    ) {
        this.autenticacaoService = autenticacaoService;
        this.loginRateLimitService = loginRateLimitService;
        this.requestValidator = requestValidator;
    }

    @PostMapping("/login")
    public ResponseEntity<TokenDTO> login(
            @RequestBody AutenticacaoDTO dados,
            HttpServletRequest request
    ) {
        requestValidator.validar(dados);

        LoginRateLimitService.Tentativa tentativa = loginRateLimitService
                .registrarTentativa(request.getRemoteAddr(), dados.email());

        // A transação só começa depois de uma tentativa ser admitida.
        TokenDTO token = autenticacaoService.autenticar(dados);

        // A chamada retorna após o commit da transação do service.
        loginRateLimitService.registrarSucesso(tentativa);
        return ResponseEntity.ok(token);
    }
}
