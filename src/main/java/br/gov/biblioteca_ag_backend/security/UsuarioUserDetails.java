package br.gov.biblioteca_ag_backend.security;

import br.gov.biblioteca_ag_backend.enums.TipoUsuario;
import br.gov.biblioteca_ag_backend.model.Usuario;

import lombok.Getter;

import org.jspecify.annotations.Nullable;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class UsuarioUserDetails implements UserDetails {

    private final Usuario usuario;

    public UsuarioUserDetails(Usuario usuario) {

        this.usuario = usuario;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        TipoUsuario tipoUsuario = usuario.getTipoUsuario();

        if (tipoUsuario == null) {
            return List.of();
        }

        return switch (tipoUsuario) {

            case ADMIN -> List.of(
                    new SimpleGrantedAuthority("ROLE_ADMIN"),
                    new SimpleGrantedAuthority("ROLE_BIBLIOTECARIO"),
                    new SimpleGrantedAuthority("ROLE_LEITOR")
            );

            case BIBLIOTECARIO -> List.of(
                    new SimpleGrantedAuthority("ROLE_BIBLIOTECARIO"),
                    new SimpleGrantedAuthority("ROLE_LEITOR")
            );

            case LEITOR -> List.of(
                    new SimpleGrantedAuthority("ROLE_LEITOR")
            );
        };
    }

    @Override
    public @Nullable String getPassword() {

        return usuario.getSenhaHash();
    }

    @Override
    public String getUsername() {

        return usuario.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {

        return true;
    }

    @Override
    public boolean isAccountNonLocked() {

        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {

        return true;
    }

    @Override
    public boolean isEnabled() {

        return usuario.isAtivo()
                && usuario.getAnonimizadoEm() == null
                && usuario.getTipoUsuario() != null;
    }
}