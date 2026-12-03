package br.gov.biblioteca_ag_backend.controller;

import br.gov.biblioteca_ag_backend.dto.autenticacao.AutenticacaoDTO;
import br.gov.biblioteca_ag_backend.dto.autenticacao.TokenDTO;
import br.gov.biblioteca_ag_backend.model.Usuario;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;
import br.gov.biblioteca_ag_backend.security.UsuarioUserDetails;
import br.gov.biblioteca_ag_backend.service.TokenService;
import br.gov.biblioteca_ag_backend.validation.RequestValidator;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Objects;
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;
    private final RequestValidator requestValidator;

    public AuthController(AuthenticationManager authenticationManager,
                          TokenService tokenService,
                          UsuarioRepository usuarioRepository,
                          RequestValidator requestValidator) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
        this.requestValidator = requestValidator;
    }

    @PostMapping("/login")
    @Transactional
    public ResponseEntity<TokenDTO> login(@RequestBody AutenticacaoDTO dados) {
        requestValidator.validar(dados);

        var usernamePassword = new UsernamePasswordAuthenticationToken(dados.email(), dados.senha());
        Authentication auth = this.authenticationManager.authenticate(usernamePassword);

        UsuarioUserDetails userDetails = (UsuarioUserDetails) Objects.requireNonNull(auth.getPrincipal());
        Usuario usuario = userDetails.getUsuario();

        usuario.setUltimoAcessoEm(LocalDateTime.now());
        usuarioRepository.save(usuario);

        String token = tokenService.gerarToken(userDetails);

        return ResponseEntity.ok(new TokenDTO(token));
    }
}
