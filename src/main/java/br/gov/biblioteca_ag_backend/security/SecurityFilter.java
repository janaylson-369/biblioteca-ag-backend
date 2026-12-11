package br.gov.biblioteca_ag_backend.security;

import br.gov.biblioteca_ag_backend.model.Usuario;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;
import br.gov.biblioteca_ag_backend.service.TokenService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    private final UsuarioRepository usuarioRepository;

    public SecurityFilter(
            TokenService tokenService,
            UsuarioRepository usuarioRepository
    ) {

        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String token = recuperarToken(request);

        if (token != null
                && SecurityContextHolder.getContext()
                .getAuthentication() == null) {

            autenticarUsuario(token, request);
        }

        filterChain.doFilter(request, response);
    }

    private void autenticarUsuario(
            String token,
            HttpServletRequest request
    ) {

        TokenService.IdentidadeToken identidade =
                tokenService.validarIdentidade(token);

        if (identidade == null) {
            return;
        }

        Usuario usuario = usuarioRepository
                .findByEmail(identidade.email())
                .orElse(null);

        if (usuario == null) {
            return;
        }

        if (!Objects.equals(
                usuario.getIdUsuario(),
                identidade.idUsuario()
        )) {
            return;
        }

        UsuarioUserDetails userDetails =
                new UsuarioUserDetails(usuario);

        if (!userDetails.isEnabled()
                || !userDetails.isAccountNonLocked()
                || !userDetails.isAccountNonExpired()
                || !userDetails.isCredentialsNonExpired()
                || userDetails.getAuthorities().isEmpty()) {

            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        authentication.setDetails(
                new WebAuthenticationDetailsSource()
                        .buildDetails(request)
        );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }

    private String recuperarToken(
            HttpServletRequest request
    ) {

        String authHeader =
                request.getHeader("Authorization");

        if (authHeader == null
                || !authHeader.regionMatches(
                true,
                0,
                "Bearer ",
                0,
                7
        )) {

            return null;
        }

        String token = authHeader.substring(7).trim();

        return token.isBlank() ? null : token;
    }
}