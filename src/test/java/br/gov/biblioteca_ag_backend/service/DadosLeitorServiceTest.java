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
import br.gov.biblioteca_ag_backend.dto.dadosLeitor.*;

class DadosLeitorServiceTest {
    UsuarioRepository usuarios;
    DadosLeitorRepository dados;
    DadosLeitorService service;
    Usuario leitor;
    
    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        dados = mock(DadosLeitorRepository.class);
        service = new DadosLeitorService(dados, usuarios);
        leitor = Fixtures.usuario(1, TipoUsuario.LEITOR);
        Fixtures.autenticar(usuarios, leitor);
        when(usuarios.findById(1L)).thenReturn(Optional.of(leitor));
        when(dados.save(any(DadosLeitor.class))).thenAnswer((i)->i.getArgument(0));
    }
    
    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }
    
    CriarDadosLeitorDTO dto(String nome, String contato, Boolean consentimento) {
        return new CriarDadosLeitorDTO(Fixtures.hoje().minusYears(25), null, null, null, null, nome, contato, consentimento);
    }
    
    @Test
    void cadastraDadosDeAdulto() {
        leitor.setDadosLeitor(null);
        service.cadastrarDados(1L, dto(null, null, false));
        assertNotNull(leitor.getDadosLeitor());
        assertSame(leitor, leitor.getDadosLeitor().getUsuario());
    }
    
    @Test
    void impedeCadastroDuplicado() {
        assertThrows(ResourceAlreadyExistsException.class, ()->service.cadastrarDados(1L, dto(null, null, false)));
        verify(dados, never()).save(any());
    }
    
    @Test
    void impedeAcessoDeOutroLeitor() {
        assertThrows(AccessDeniedException.class, ()->service.buscarPorUsuarioId(2L));
    }
    
    @Test
    void exigeNomeQuandoConsentimentoInformado() {
        leitor.setDadosLeitor(null);
        assertThrows(RequestValidationException.class, ()->service.cadastrarDados(1L, dto(null, "contato", true)));
    }
    
    @Test
    void exigeContatoQuandoConsentimentoInformado() {
        leitor.setDadosLeitor(null);
        assertThrows(RequestValidationException.class, ()->service.cadastrarDados(1L, dto("Respons\u00e1vel", null, true)));
    }
    
    @Test
    void registraConsentimento() {
        leitor.setDadosLeitor(null);
        service.cadastrarDados(1L, dto("Respons\u00e1vel", "contato", true));
        assertNotNull(leitor.getDadosLeitor().getConsentimentoResponsavelEm());
    }
    
    @Test
    void invalidaConsentimentoQuandoResponsavelMuda() {
        DadosLeitor d = leitor.getDadosLeitor();
        d.setNomeResponsavel("Anterior");
        d.setConsentimentoResponsavelEm(Fixtures.agora());
        service.atualizar(1L, new AtualizarDadosLeitorDTO(null, null, null, null, null, "Novo", null));
        assertNull(d.getConsentimentoResponsavelEm());
    }
    
    @Test
    void rejeitaBloqueioComDataPassada() {
        assertThrows(RequestValidationException.class, ()->service.aplicarBloqueio(1L, "Motivo", Fixtures.hoje().minusDays(1)));
    }
    
    @Test
    void aplicaERemoveBloqueio() {
        Fixtures.autenticar(usuarios, Fixtures.usuario(2, TipoUsuario.ADMIN));
        service.aplicarBloqueio(1L, "Motivo", Fixtures.hoje());
        assertTrue(leitor.getDadosLeitor().estaBloqueado());
        service.removerBloqueio(1L);
        assertFalse(leitor.getDadosLeitor().estaBloqueado());
    }
}
