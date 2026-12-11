package br.gov.biblioteca_ag_backend.service;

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
import br.gov.biblioteca_ag_backend.dto.emprestimo.*;

class EmprestimoServiceTest {
    EmprestimoRepository emprestimos;
    UsuarioRepository usuarios;
    ExemplarRepository exemplares;
    ReservaRepository reservas;
    EmprestimoService service;
    Usuario leitor;
    Usuario admin;
    Livro livro;
    Exemplar exemplar;
    
    @BeforeEach
    void preparar() {
        emprestimos = mock(EmprestimoRepository.class);
        usuarios = mock(UsuarioRepository.class);
        exemplares = mock(ExemplarRepository.class);
        reservas = mock(ReservaRepository.class);
        service = new EmprestimoService(emprestimos, usuarios, exemplares, reservas, 48, 7, 2, 60);
        leitor = Fixtures.usuario(1, TipoUsuario.LEITOR);
        admin = Fixtures.usuario(2, TipoUsuario.ADMIN);
        livro = Fixtures.livro(10);
        exemplar = Fixtures.exemplar(20, livro);
        Fixtures.autenticar(usuarios, admin);
        when(usuarios.findById(1L)).thenReturn(Optional.of(leitor));
        when(exemplares.findById(20L)).thenReturn(Optional.of(exemplar));
        when(exemplares.countByLivro_IdAndStatus(10L, StatusExemplar.DISPONIVEL)).thenReturn(1L);
        when(emprestimos.save(any(Emprestimo.class))).thenAnswer((i)->{
            Emprestimo e = i.getArgument(0);
            e.setId(99L);
            return e;
        });
    }
    
    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }
    
    CriarEmprestimoDTO dto(long dias) {
        return new CriarEmprestimoDTO(1L, 20L, dias);
    }
    
    Emprestimo aberto() {
        Emprestimo e = Fixtures.emprestimo(99, leitor, exemplar);
        when(emprestimos.findById(99L)).thenReturn(Optional.of(e));
        return e;
    }
    
    @ParameterizedTest
    @ValueSource(longs = {3, 30})
    void aceitaLimitesDoPrazo(long dias) {
        var r = service.cadastrarSemReserva(dto(dias));
        assertEquals(StatusEmprestimo.EM_ANDAMENTO, r.statusEmprestimo());
        assertEquals(StatusExemplar.EMPRESTADO, exemplar.getStatus());
        assertEquals(r.dataEmprestimo().plusDays(dias), r.dataPrevisaoDevolucao());
    }
    
    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 2, 31})
    void rejeitaPrazoInvalido(long dias) {
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(dias)));
        verify(emprestimos, never()).save(any());
    }
    
    @Test
    void leitorNaoPodeCadastrarEmprestimo() {
        Fixtures.autenticar(usuarios, leitor);
        assertThrows(AccessDeniedException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void rejeitaQuartoEmprestimoAberto() {
        when(emprestimos.countByUsuario_IdUsuarioAndStatusIn(eq(1L), anyCollection())).thenReturn(3L);
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void rejeitaUsuarioBloqueado() {
        leitor.getDadosLeitor().aplicarBloqueio("Teste", Fixtures.hoje());
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void rejeitaUsuarioInativo() {
        leitor.setAtivo(false);
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void rejeitaEmprestimoAtrasado() {
        when(emprestimos.existeEmprestimoAtrasado(eq(1L), any())).thenReturn(true);
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @ParameterizedTest
    @EnumSource(value = StatusExemplar.class, names = {"EMPRESTADO", "MANUTENCAO", "EXTRAVIADO"})
    void rejeitaExemplarIndisponivel(StatusExemplar s) {
        exemplar.setStatus(s);
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void rejeitaEmprestimoDuplicado() {
        when(emprestimos.existsByUsuario_IdUsuarioAndExemplar_Livro_IdAndStatusIn(eq(1L), eq(10L), anyCollection())).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void protegeExemplarReservado() {
        when(reservas.countByLivro_IdAndStatusAndDataReservaAfter(eq(10L), eq(StatusReserva.ATIVA), any())).thenReturn(1L);
        assertThrows(RequestValidationException.class, ()->service.cadastrarSemReserva(dto(5)));
    }
    
    @Test
    void atendeReservaEAssociaEmprestimo() {
        Reserva r = Fixtures.reserva(40, leitor, livro);
        when(reservas.findById(40L)).thenReturn(Optional.of(r));
        var resposta = service.cadastrarComReserva(new CriarEmprestimoComReservaDTO(40L, 20L, 5L));
        assertEquals(StatusReserva.ATENDIDA, r.getStatus());
        assertEquals(40L, resposta.id_reserva());
        assertSame(r, r.getEmprestimo().getReserva());
        assertEquals(StatusExemplar.EMPRESTADO, exemplar.getStatus());
    }
    
    @Test
    void rejeitaReservaVencida() {
        Reserva r = Fixtures.reserva(40, leitor, livro);
        r.setDataReserva(Fixtures.agora().minusHours(49));
        when(reservas.findById(40L)).thenReturn(Optional.of(r));
        assertThrows(RequestValidationException.class, ()->service.cadastrarComReserva(new CriarEmprestimoComReservaDTO(40L, 20L, 5L)));
    }
    
    @Test
    void rejeitaExemplarDeOutroLivro() {
        Reserva r = Fixtures.reserva(40, leitor, Fixtures.livro(11));
        when(reservas.findById(40L)).thenReturn(Optional.of(r));
        assertThrows(RequestValidationException.class, ()->service.cadastrarComReserva(new CriarEmprestimoComReservaDTO(40L, 20L, 5L)));
    }
    
    @Test
    void devolveNoPrazo() {
        Emprestimo e = aberto();
        service.devolver(99L);
        assertEquals(StatusEmprestimo.CONCLUIDO, e.getStatus());
        assertEquals(StatusExemplar.DISPONIVEL, exemplar.getStatus());
        assertNotNull(e.getDataDevolucaoReal());
        assertFalse(leitor.getDadosLeitor().estaBloqueado());
    }
    
    @Test
    void devolucaoAtrasadaBloqueiaPorSeteDiasInclusivos() {
        Emprestimo e = aberto();
        e.setDataPrevisaoDevolucao(Fixtures.agora().minusDays(1));
        service.devolver(99L);
        assertTrue(leitor.getDadosLeitor().estaBloqueado());
        assertEquals(Fixtures.hoje().plusDays(6), leitor.getDadosLeitor().getBloqueioAte());
    }
    
    @Test
    void devolucaoNaoEncurtaBloqueioExistente() {
        Emprestimo e = aberto();
        e.setStatus(StatusEmprestimo.ATRASADO);
        LocalDate fim = Fixtures.hoje().plusDays(20);
        leitor.getDadosLeitor().aplicarBloqueio("Anterior", fim);
        service.devolver(99L);
        assertEquals(fim, leitor.getDadosLeitor().getBloqueioAte());
    }
    
    @Test
    void naoDevolveDuasVezes() {
        Emprestimo e = aberto();
        e.setStatus(StatusEmprestimo.CONCLUIDO);
        assertThrows(RequestValidationException.class, ()->service.devolver(99L));
    }
    
    @Test
    void renovaEmprestimoProprio() {
        Emprestimo e = aberto();
        Fixtures.autenticar(usuarios, leitor);
        LocalDateTime antes = e.getDataPrevisaoDevolucao();
        service.renovar(99L, 5);
        assertEquals(antes.plusDays(5), e.getDataPrevisaoDevolucao());
        assertEquals(1, e.getQuantidadeRenovacoes());
    }
    
    @Test
    void rejeitaRenovacaoAlheia() {
        aberto();
        Fixtures.autenticar(usuarios, Fixtures.usuario(3, TipoUsuario.LEITOR));
        assertThrows(AccessDeniedException.class, ()->service.renovar(99L, 5));
    }
    
    @Test
    void rejeitaTerceiraRenovacao() {
        Emprestimo e = aberto();
        e.setQuantidadeRenovacoes(2);
        assertThrows(RequestValidationException.class, ()->service.renovar(99L, 5));
    }
    
    @Test
    void rejeitaPrazoTotalAcimaDeSessentaDias() {
        Emprestimo e = aberto();
        e.setDataEmprestimo(Fixtures.agora().minusDays(30));
        e.setDataPrevisaoDevolucao(Fixtures.agora().plusDays(29));
        assertThrows(RequestValidationException.class, ()->service.renovar(99L, 5));
    }
    
    @Test
    void rejeitaRenovacaoQuandoOutroReservou() {
        aberto();
        when(reservas.existsByLivro_IdAndStatusAndUsuario_IdUsuarioNotAndDataReservaAfter(eq(10L), eq(StatusReserva.ATIVA), eq(1L), any())).thenReturn(true);
        assertThrows(RequestValidationException.class, ()->service.renovar(99L, 5));
    }
    
    @Test
    void agendaAtualizacaoDeAtrasos() {
        service.atualizarEmprestimosAtrasados();
        verify(emprestimos).atualizarStatusAtrasados(eq(StatusEmprestimo.EM_ANDAMENTO), eq(StatusEmprestimo.ATRASADO), any());
    }
}
