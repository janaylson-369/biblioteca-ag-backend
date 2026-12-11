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
import br.gov.biblioteca_ag_backend.dto.usuario.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class UsuarioServiceTest {
    UsuarioRepository usuarios;
    DadosLeitorRepository dados;
    PasswordEncoder encoder;
    UsuarioService service;
    Usuario leitor;
    
    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        dados = mock(DadosLeitorRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UsuarioService(usuarios, dados, encoder);
        leitor = Fixtures.usuario(1, TipoUsuario.LEITOR);
        Fixtures.autenticar(usuarios, leitor);
        when(usuarios.findById(1L)).thenReturn(Optional.of(leitor));
    }
    
    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }
    
    CriarUsuarioDTO dto(String senha) {
        return new CriarUsuarioDTO("Novo", null, "novo@example.test", senha);
    }
    
    @Test
    void cadastraLeitorComHash() {
        when(encoder.encode("senha123")).thenReturn("hash-novo");
        when(usuarios.save(any(Usuario.class))).thenAnswer((i)->i.getArgument(0));
        var resposta = service.cadastrar(dto("senha123"));
        assertEquals(TipoUsuario.LEITOR, resposta.tipoUsuario());
        assertTrue(resposta.ativo());
        var captor = org.mockito.ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertEquals("hash-novo", captor.getValue().getSenhaHash());
    }
    
    @Test
    void rejeitaEmailDuplicado() {
        when(usuarios.existsByEmail("novo@example.test")).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, ()->service.cadastrar(dto("senha123")));
        verify(encoder, never()).encode(any());
    }
    
    @Test
    void rejeitaSenhaCurta() {
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto("1234")));
    }
    
    @Test
    void rejeitaSenhaMultibyteMaiorQue72Bytes() {
        assertThrows(RequestValidationException.class, ()->service.cadastrar(dto("\u00e1".repeat(37))));
    }
    
    @Test
    void leitorConsultaProprioCadastro() {
        assertEquals(1L, service.buscarPorId(1L).id());
    }
    
    @Test
    void leitorNaoConsultaOutroCadastro() {
        assertThrows(AccessDeniedException.class, ()->service.buscarPorId(2L));
        verify(usuarios, never()).findById(2L);
    }
    
    @Test
    void contaDesativadaNaoConsulta() {
        leitor.setAtivo(false);
        assertThrows(AccessDeniedException.class, ()->service.buscarPorId(1L));
    }
    
    @Test
    void bibliotecarioNaoGerenciaAdmin() {
        Fixtures.autenticar(usuarios, Fixtures.usuario(2, TipoUsuario.BIBLIOTECARIO));
        Usuario admin = Fixtures.usuario(3, TipoUsuario.ADMIN);
        when(usuarios.findById(3L)).thenReturn(Optional.of(admin));
        assertThrows(AccessDeniedException.class, ()->service.excluir(3L));
        verify(usuarios, never()).delete(any());
    }
    
    @Test
    void senhaAtualIncorretaNaoAlteraHash() {
        assertThrows(RequestValidationException.class, ()->service.alterarSenha("errada", "novaSenha"));
        assertEquals("hash-ficticio", leitor.getSenhaHash());
    }
    
    @Test
    void rejeitaReutilizacaoDaSenha() {
        when(encoder.matches("senha123", "hash-ficticio")).thenReturn(true);
        assertThrows(RequestValidationException.class, ()->service.alterarSenha("senha123", "senha123"));
    }
    
    @Test
    void trocaSenhaComHashNovo() {
        when(encoder.matches("antiga", "hash-ficticio")).thenReturn(true);
        when(encoder.encode("novaSenha")).thenReturn("hash-novo");
        service.alterarSenha("antiga", "novaSenha");
        assertEquals("hash-novo", leitor.getSenhaHash());
    }
    
    @Test
    void usuarioDesconhecidoNaoAutentica() {
        assertThrows(UsernameNotFoundException.class, ()->service.loadUserByUsername("ausente@example.test"));
    }
}
