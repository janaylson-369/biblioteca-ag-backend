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

    // Permite recuperar a entidade original no Controller/Service quando necessário
    private final Usuario usuario;

    public UsuarioUserDetails(Usuario usuario) {
        this.usuario = usuario;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (usuario.getTipoUsuario() == TipoUsuario.ADMIN) return List.of(
                new SimpleGrantedAuthority("ROLE_ADMIN"),
                new SimpleGrantedAuthority("ROLE_BIBLIOTECARIO"),
                new SimpleGrantedAuthority("ROLE_LEITOR"));

        if (usuario.getTipoUsuario() == TipoUsuario.BIBLIOTECARIO) return List.of(
                new SimpleGrantedAuthority("ROLE_BIBLIOTECARIO"),
                new SimpleGrantedAuthority("ROLE_LEITOR"));

        return List.of(new SimpleGrantedAuthority("ROLE_LEITOR"));
    }

    @Override
    public @Nullable String getPassword() {
        return this.usuario.getSenhaHash();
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
        return usuario.isAtivo();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return this.usuario.isAtivo();
    }

}
