package br.gov.biblioteca_ag_backend.validation;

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
import jakarta.validation.Validation;
import br.gov.biblioteca_ag_backend.dto.emprestimo.CriarEmprestimoDTO;

class ValidacaoTest {
    static final Set<String> CAMPOS = Set.of("id", "nome");
    
    @Test
    void paginacaoPadrao() {
        var p = PaginacaoValidator.validar(null, CAMPOS, "id");
        assertEquals(0, p.getPageNumber());
        assertEquals(10, p.getPageSize());
        assertEquals(Sort.by("id"), p.getSort());
    }
    
    @Test
    void limitaTamanhoDaPagina() {
        var p = PaginacaoValidator.validar(PageRequest.of(2, 1000), CAMPOS, "id");
        assertEquals(100, p.getPageSize());
        assertEquals(2, p.getPageNumber());
    }
    
    @Test
    void acrescentaCriterioDesempate() {
        var p = PaginacaoValidator.validar(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "nome")), CAMPOS, "id");
        assertEquals(Sort.by(Sort.Direction.DESC, "nome").and(Sort.by("id")), p.getSort());
    }
    
    @Test
    void rejeitaCampoPrivado() {
        assertThrows(RequestValidationException.class, ()->PaginacaoValidator.validar(PageRequest.of(0, 10, Sort.by("senhaHash")), CAMPOS, "id"));
    }
    
    @Test
    void validaDtoReal() {
        try (var factory = Validation.buildDefaultValidatorFactory();) {
            var validator = new RequestValidator(factory.getValidator());
            var e = assertThrows(RequestValidationException.class, ()->validator.validar(new CriarEmprestimoDTO(-1L, null, 31L)));
            assertTrue(e.getErrors().keySet().containsAll(Set.of("id_usuario", "id_exemplar", "diasEmprestimo")));
        }
    }
    
    @Test
    void exigeArquivoQuandoObrigatorio() {
        try (var factory = Validation.buildDefaultValidatorFactory();) {
            var validator = new RequestValidator(factory.getValidator());
            var e = assertThrows(RequestValidationException.class, ()->validator.validar(new CriarEmprestimoDTO(1L, 2L, 3L), null, true, "capa"));
            assertTrue(e.getErrors().containsKey("capa"));
        }
    }
    
    @Test
    void rejeitaDtoNulo() {
        try (var factory = Validation.buildDefaultValidatorFactory();) {
            var validator = new RequestValidator(factory.getValidator());
            assertThrows(RequestValidationException.class, ()->validator.validar(null));
        }
    }
}
