package br.gov.biblioteca_ag_backend.model;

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

class DominioTest {
    
    @Test
    void contaApenasExemplaresDisponiveis() {
        Livro l = Fixtures.livro(1);
        Fixtures.exemplar(1, l);
        Fixtures.exemplar(2, l).setStatus(StatusExemplar.MANUTENCAO);
        Fixtures.exemplar(3, l).setStatus(StatusExemplar.EMPRESTADO);
        assertEquals(1, l.obterExemplaresDisponiveis());
    }
    
    @Test
    void reservaCanceladaNaoPodeSerAtendida() {
        Reserva r = Fixtures.reserva(1, Fixtures.usuario(1, TipoUsuario.LEITOR), Fixtures.livro(1));
        r.cancelar();
        assertThrows(RequestValidationException.class, r::marcarAtendida);
    }
    
    @Test
    void reservaExpiradaNaoPodeSerCancelada() {
        Reserva r = Fixtures.reserva(1, Fixtures.usuario(1, TipoUsuario.LEITOR), Fixtures.livro(1));
        r.expirar();
        assertTrue(r.verificarExpiracao());
        assertThrows(RequestValidationException.class, r::cancelar);
    }
    
    @Test
    void atrasoEfetivoIndependeDaExecucaoDoAgendador() {
        Emprestimo e = Fixtures.emprestimo(1, Fixtures.usuario(1, TipoUsuario.LEITOR), Fixtures.exemplar(1, Fixtures.livro(1)));
        e.setDataPrevisaoDevolucao(Fixtures.agora().minusDays(1));
        assertEquals(StatusEmprestimo.ATRASADO, e.getStatusEfetivo());
        assertEquals(StatusEmprestimo.EM_ANDAMENTO, e.getStatus());
        e.marcarAtrasado();
        assertEquals(StatusEmprestimo.ATRASADO, e.getStatus());
    }
    
    @Test
    void bloqueioExpiradoNaoImpedeUso() {
        DadosLeitor d = new DadosLeitor();
        d.setBloqueio(true);
        d.setBloqueioAte(Fixtures.hoje().minusDays(1));
        assertFalse(d.estaBloqueado());
    }
    
    @Test
    void identificaLimiteDeDozeAnos() {
        DadosLeitor d = new DadosLeitor();
        d.setDataNascimento(Fixtures.hoje().minusYears(12).plusDays(1));
        assertTrue(d.isMenorDeDozeAnos());
        d.setDataNascimento(Fixtures.hoje().minusYears(12));
        assertFalse(d.isMenorDeDozeAnos());
    }
    
    @Test
    void anonimizaUsuarioERevogaAtivacao() {
        Usuario u = Fixtures.usuario(1, TipoUsuario.LEITOR);
        String anterior = u.getEmail();
        u.anonimizarTitular();
        assertFalse(u.isAtivo());
        assertNotEquals(anterior, u.getEmail());
        assertNull(u.getTelefone());
        assertNotNull(u.getAnonimizadoEm());
        assertFalse(new UsuarioUserDetails(u).isEnabled());
    }
}
