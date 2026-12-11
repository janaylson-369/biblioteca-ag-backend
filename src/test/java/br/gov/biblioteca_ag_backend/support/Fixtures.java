package br.gov.biblioteca_ag_backend.support;

import br.gov.biblioteca_ag_backend.model.*;
import br.gov.biblioteca_ag_backend.enums.*;
import br.gov.biblioteca_ag_backend.exceptions.*;
import br.gov.biblioteca_ag_backend.repository.*;
import br.gov.biblioteca_ag_backend.security.UsuarioUserDetails;
import br.gov.biblioteca_ag_backend.support.Fixtures;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.data.domain.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

public final class Fixtures {
    
    private Fixtures() {
    }
    public static final ZoneId ZONA = ZoneId.of("America/Fortaleza");
    
    public static LocalDateTime agora() {
        return LocalDateTime.now(ZONA);
    }
    
    public static LocalDate hoje() {
        return LocalDate.now(ZONA);
    }
    
    public static Usuario usuario(long id, TipoUsuario tipo) {
        Usuario u = new Usuario("Pessoa " + id, "83999999999", "pessoa" + id + "@example.test", "hash-ficticio");
        u.setIdUsuario(id);
        u.setTipoUsuario(tipo);
        u.setAtivo(true);
        if (tipo == TipoUsuario.LEITOR) {
            DadosLeitor d = new DadosLeitor(u, hoje().minusYears(25), "Rua", "1", null, "Centro");
            d.setId(id);
            u.setDadosLeitor(d);
        }
        return u;
    }
    
    public static Livro livro(long id) {
        Livro l = new Livro();
        l.setId(id);
        l.setTitulo("Livro " + id);
        return l;
    }
    
    public static Exemplar exemplar(long id, Livro livro) {
        Exemplar e = new Exemplar(livro, "A1", "T-" + id);
        e.setId(id);
        livro.getExemplares().add(e);
        return e;
    }
    
    public static Reserva reserva(long id, Usuario u, Livro l) {
        Reserva r = new Reserva(l, u);
        r.setId(id);
        r.setDataReserva(agora().minusHours(1));
        return r;
    }
    
    public static Emprestimo emprestimo(long id, Usuario u, Exemplar e) {
        Emprestimo emp = new Emprestimo(u, e, agora().plusDays(5));
        emp.setId(id);
        emp.setDataEmprestimo(agora().minusDays(2));
        e.setStatus(StatusExemplar.EMPRESTADO);
        return emp;
    }
    
    public static void autenticar(UsuarioRepository repo, Usuario u) {
        UsuarioUserDetails p = new UsuarioUserDetails(u);
        SecurityContextHolder.getContext().setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(p, null, p.getAuthorities()));
        when(repo.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
    }
}
