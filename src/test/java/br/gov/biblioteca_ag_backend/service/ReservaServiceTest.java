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
import br.gov.biblioteca_ag_backend.dto.reserva.*;

class ReservaServiceTest {
    ReservaRepository reservas;
    UsuarioRepository usuarios;
    LivroRepository livros;
    ExemplarRepository exemplares;
    EmprestimoRepository emprestimos;
    ReservaService service;
    Usuario leitor;
    Livro livro;
    CriarReservaDTO dto;
    
    @BeforeEach
    void preparar() {
        reservas = mock(ReservaRepository.class);
        usuarios = mock(UsuarioRepository.class);
        livros = mock(LivroRepository.class);
        exemplares = mock(ExemplarRepository.class);
        emprestimos = mock(EmprestimoRepository.class);
        service = new ReservaService(reservas, usuarios, livros, exemplares, emprestimos, 48);
        leitor = Fixtures.usuario(1, TipoUsuario.LEITOR);
        livro = Fixtures.livro(10);
        dto = new CriarReservaDTO(10L, 1L);
        Fixtures.autenticar(usuarios, leitor);
        when(usuarios.findById(1L)).thenReturn(Optional.of(leitor));
        when(livros.findById(10L)).thenReturn(Optional.of(livro));
        when(exemplares.countByLivro_IdAndStatus(10L, StatusExemplar.DISPONIVEL)).thenReturn(1L);
        when(reservas.save(any(Reserva.class))).thenAnswer((i)->{
            Reserva r = i.getArgument(0);
            r.setId(100L);
            return r;
        });
    }
    
    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }
    
    @Test
    void cadastraReservaAtiva() {
        var r = service.cadastrar(dto);
        assertEquals(100L, r.id());
        assertEquals(StatusReserva.ATIVA, r.statusReserva());
        assertEquals(1L, r.id_usuario());
    }
    
    @Test
    void permiteTerDuasReservasAntesDeCadastrar() {
        when(reservas.countByStatusAndUsuario_IdUsuarioAndDataReservaAfter(eq(StatusReserva.ATIVA), eq(1L), any())).thenReturn(2L);
        assertNotNull(service.cadastrar(dto));
    }
    
    @Test
    void rejeitaQuartaReserva() {
        when(reservas.countByStatusAndUsuario_IdUsuarioAndDataReservaAfter(eq(StatusReserva.ATIVA), eq(1L), any())).thenReturn(3L);
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto));
        verify(reservas, never()).save(any());
    }
    
    @Test
    void rejeitaReservaDuplicada() {
        when(reservas.existsByUsuario_IdUsuarioAndLivro_IdAndStatusAndDataReservaAfter(eq(1L), eq(10L), eq(StatusReserva.ATIVA), any())).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, ()->service.cadastrar(dto));
    }
    
    @Test
    void rejeitaEstoqueComprometido() {
        when(reservas.countByLivro_IdAndStatusAndDataReservaAfter(eq(10L), eq(StatusReserva.ATIVA), any())).thenReturn(1L);
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto));
    }
    
    @Test
    void rejeitaLeitorBloqueado() {
        leitor.getDadosLeitor().aplicarBloqueio("Teste", Fixtures.hoje().plusDays(1));
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto));
    }
    
    @Test
    void rejeitaLeitorSemDados() {
        leitor.setDadosLeitor(null);
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto));
    }
    
    @Test
    void rejeitaLeitorComAtraso() {
        when(emprestimos.existeEmprestimoAtrasado(eq(1L), any())).thenReturn(true);
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto));
    }
    
    @Test
    void rejeitaLivroJaEmprestado() {
        when(emprestimos.existsByUsuario_IdUsuarioAndExemplar_Livro_IdAndStatusIn(eq(1L), eq(10L), anyCollection())).thenReturn(true);
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto));
    }
    
    @Test
    void impedeReservaEmNomeDeOutro() {
        assertThrows(AccessDeniedException.class, ()->service.cadastrar(new CriarReservaDTO(10L, 2L)));
        verify(reservas, never()).save(any());
    }
    
    @Test
    void impedeConsultaDeReservaAlheia() {
        Reserva r = Fixtures.reserva(20, Fixtures.usuario(2, TipoUsuario.LEITOR), livro);
        when(reservas.findById(20L)).thenReturn(Optional.of(r));
        assertThrows(AccessDeniedException.class, ()->service.buscarPorId(20L));
    }
    
    @Test
    void listaSomenteDoLeitor() {
        when(reservas.buscarComFiltros(eq(1L), isNull(), isNull(), any(Pageable.class))).thenReturn(Page.empty());
        service.listarTodos(PageRequest.of(0, 10));
        verify(reservas).buscarComFiltros(eq(1L), isNull(), isNull(), any(Pageable.class));
    }
    
    @Test
    void cancelaReservaPropria() {
        Reserva r = Fixtures.reserva(20, leitor, livro);
        when(reservas.findById(20L)).thenReturn(Optional.of(r));
        service.cancelar(20L);
        assertEquals(StatusReserva.CANCELADA, r.getStatus());
    }
    
    @Test
    void naoCancelaReservaExpiradaMesmoAntesDoAgendador() {
        Reserva r = Fixtures.reserva(20, leitor, livro);
        r.setDataReserva(Fixtures.agora().minusHours(49));
        when(reservas.findById(20L)).thenReturn(Optional.of(r));
        assertThrows(RequestValidationException.class, ()->service.cancelar(20L));
    }
    
    @Test
    void expiraReservasVencidas() {
        Reserva r = Fixtures.reserva(20, leitor, livro);
        r.setDataReserva(Fixtures.agora().minusHours(49));
        when(reservas.findByStatusAndDataReservaLessThanEqual(eq(StatusReserva.ATIVA), any())).thenReturn(List.of(r));
        service.expirarReservas();
        assertEquals(StatusReserva.EXPIRADA, r.getStatus());
    }
    
    @Test
    void rejeitaPrazoInvalido() {
        assertThrows(IllegalArgumentException.class, ()->new ReservaService(reservas, usuarios, livros, exemplares, emprestimos, 0));
    }
}
