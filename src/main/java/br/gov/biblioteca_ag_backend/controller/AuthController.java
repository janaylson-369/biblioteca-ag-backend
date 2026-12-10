package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.autenticacao.AutenticacaoDTO;
import br.gov.biblioteca_ag_backend.dto.autenticacao.TokenDTO;

import br.gov.biblioteca_ag_backend.model.Usuario;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;

import br.gov.biblioteca_ag_backend.security.UsuarioUserDetails;
import br.gov.biblioteca_ag_backend.service.TokenService;

import br.gov.biblioteca_ag_backend.validation.RequestValidator;

import org.springframework.http.ResponseEntity;

import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Fortaleza");

    private final AuthenticationManager authenticationManager;

    private final TokenService tokenService;

    private final UsuarioRepository usuarioRepository;

    private final RequestValidator requestValidator;

    public AuthController(
            AuthenticationManager authenticationManager,
            TokenService tokenService,
            UsuarioRepository usuarioRepository,
            RequestValidator requestValidator
    ) {

        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
        this.requestValidator = requestValidator;
    }

    @PostMapping("/login")
    @Transactional
    public ResponseEntity<TokenDTO> login(
            @RequestBody AutenticacaoDTO dados
    ) {

        requestValidator.validar(dados);

        if (dados.senha().getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BadCredentialsException(
                    "E-mail ou senha inválidos."
            );
        }

        Authentication authentication;

        try {

            UsernamePasswordAuthenticationToken credenciais =
                    new UsernamePasswordAuthenticationToken(
                            dados.email(),
                            dados.senha()
                    );

            authentication =
                    authenticationManager.authenticate(
                            credenciais
                    );

        } catch (
                BadCredentialsException
                | UsernameNotFoundException
                | AccountStatusException exception
        ) {

            throw new BadCredentialsException(
                    "E-mail ou senha inválidos."
            );
        }

        if (!(authentication.getPrincipal()
                instanceof UsuarioUserDetails userDetails)) {

            throw new IllegalStateException(
                    "Principal de autenticação incompatível."
            );
        }

        if (!userDetails.isEnabled()) {

            throw new BadCredentialsException(
                    "E-mail ou senha inválidos."
            );
        }

        Usuario usuario = usuarioRepository
                .findById(
                        userDetails.getUsuario().getIdUsuario()
                )
                .orElseThrow(() -> new BadCredentialsException(
                        "E-mail ou senha inválidos."
                ));

        if (!usuario.isAtivo()
                || usuario.getAnonimizadoEm() != null
                || usuario.getTipoUsuario() == null) {

            throw new BadCredentialsException(
                    "E-mail ou senha inválidos."
            );
        }

        usuario.setUltimoAcessoEm(
                LocalDateTime.now(FUSO_HORARIO)
        );

        String token = tokenService.gerarToken(
                new UsuarioUserDetails(usuario)
        );

        return ResponseEntity.ok(
                new TokenDTO(token)
        );
    }
}