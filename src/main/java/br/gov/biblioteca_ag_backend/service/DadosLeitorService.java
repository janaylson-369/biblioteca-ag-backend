package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.dadosLeitor.AtualizarDadosLeitorDTO;
import br.gov.biblioteca_ag_backend.dto.dadosLeitor.CriarDadosLeitorDTO;
import br.gov.biblioteca_ag_backend.dto.dadosLeitor.DadosLeitorCompletoDTO;

import br.gov.biblioteca_ag_backend.enums.TipoUsuario;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;

import br.gov.biblioteca_ag_backend.model.DadosLeitor;
import br.gov.biblioteca_ag_backend.model.Usuario;

import br.gov.biblioteca_ag_backend.repository.DadosLeitorRepository;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;

@Service
public class DadosLeitorService {

    private final DadosLeitorRepository dadosLeitorRepository;
    private final UsuarioRepository usuarioRepository;

    public DadosLeitorService(
            DadosLeitorRepository dadosLeitorRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.dadosLeitorRepository = dadosLeitorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public DadosLeitorCompletoDTO cadastrarDados(
            Long idUsuario,
            CriarDadosLeitorDTO dto
    ) {

        validarPermissaoAcesso(idUsuario);

        Usuario usuario = obterUsuario(idUsuario);

        validarUsuarioLeitor(usuario);

        if (usuario.getDadosLeitor() != null) {

            throw new ResourceAlreadyExistsException(
                    "dados leitor",
                    "O usuário já possui dados de leitor cadastrados."
            );
        }

        DadosLeitor dadosLeitor = new DadosLeitor(
                usuario,
                dto.dataNascimento(),
                dto.logradouro(),
                dto.numero(),
                dto.complemento(),
                dto.bairro()
        );

        dadosLeitor.setNomeResponsavel(dto.nomeResponsavel());
        dadosLeitor.setContatoResponsavel(dto.contatoResponsavel());

        if (Boolean.TRUE.equals(dto.consentimentoResponsavel())) {

            validarDadosResponsavel(dadosLeitor);

            dadosLeitor.setConsentimentoResponsavelEm(
                    LocalDateTime.now(
                            ZoneId.of("America/Fortaleza")
                    )
            );
        }

        DadosLeitor salvo =
                dadosLeitorRepository.save(dadosLeitor);

        usuario.setDadosLeitor(salvo);

        return DadosLeitorCompletoDTO.fromEntity(
                usuario,
                salvo
        );
    }

    @Transactional(readOnly = true)
    public DadosLeitorCompletoDTO buscarPorUsuarioId(
            Long idUsuario
    ) {

        validarPermissaoAcesso(idUsuario);

        Usuario usuario = obterUsuario(idUsuario);

        DadosLeitor dadosLeitor = obterDadosLeitor(usuario);

        return DadosLeitorCompletoDTO.fromEntity(
                usuario,
                dadosLeitor
        );
    }

    @Transactional
    public DadosLeitorCompletoDTO atualizar(
            Long idUsuario,
            AtualizarDadosLeitorDTO dto
    ) {

        validarPermissaoAcesso(idUsuario);

        Usuario usuario = obterUsuario(idUsuario);

        DadosLeitor dadosLeitor = obterDadosLeitor(usuario);

        if (dto.dataNascimento() != null) {
            dadosLeitor.setDataNascimento(dto.dataNascimento());
        }

        if (dto.bairro() != null) {
            dadosLeitor.setBairro(dto.bairro());
        }

        if (dto.complemento() != null) {
            dadosLeitor.setComplemento(dto.complemento());
        }

        if (dto.logradouro() != null) {
            dadosLeitor.setLogradouro(dto.logradouro());
        }

        if (dto.numero() != null) {
            dadosLeitor.setNumero(dto.numero());
        }

        boolean responsavelAlterado = false;

        if (dto.nomeResponsavel() != null
                && !Objects.equals(
                dto.nomeResponsavel(),
                dadosLeitor.getNomeResponsavel()
        )) {

            dadosLeitor.setNomeResponsavel(dto.nomeResponsavel());

            responsavelAlterado = true;
        }

        if (dto.contatoResponsavel() != null
                && !Objects.equals(
                dto.contatoResponsavel(),
                dadosLeitor.getContatoResponsavel()
        )) {

            dadosLeitor.setContatoResponsavel(
                    dto.contatoResponsavel()
            );

            responsavelAlterado = true;
        }

        if (responsavelAlterado) {
            dadosLeitor.setConsentimentoResponsavelEm(null);
        }

        return DadosLeitorCompletoDTO.fromEntity(
                usuario,
                dadosLeitor
        );
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public DadosLeitorCompletoDTO aplicarBloqueio(
            Long idUsuario,
            String motivo,
            LocalDate ate
    ) {

        Usuario usuario = obterUsuario(idUsuario);

        DadosLeitor dadosLeitor = obterDadosLeitor(usuario);

        validarBloqueio(motivo, ate);

        dadosLeitor.aplicarBloqueio(motivo, ate);

        return DadosLeitorCompletoDTO.fromEntity(
                usuario,
                dadosLeitor
        );
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public DadosLeitorCompletoDTO removerBloqueio(Long idUsuario) {

        Usuario usuario = obterUsuario(idUsuario);

        DadosLeitor dadosLeitor = obterDadosLeitor(usuario);

        dadosLeitor.removerBloqueio();

        return DadosLeitorCompletoDTO.fromEntity(
                usuario,
                dadosLeitor
        );
    }

    // ==================================================
    // BUSCA DE ENTIDADES
    // ==================================================

    private Usuario obterUsuario(Long idUsuario) {

        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id usuario",
                        String.format(
                                "Usuário de id %d inexistente.",
                                idUsuario
                        )
                ));
    }

    private DadosLeitor obterDadosLeitor(Usuario usuario) {

        DadosLeitor dadosLeitor = usuario.getDadosLeitor();

        if (dadosLeitor == null) {

            throw new ResourceNotFoundException(
                    "dados leitor",
                    String.format(
                            "O usuário de id %d não possui dados de leitor.",
                            usuario.getIdUsuario()
                    )
            );
        }

        return dadosLeitor;
    }

    private Usuario obterUsuarioAutenticado() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AccessDeniedException(
                    "Usuário não autenticado."
            );
        }

        Usuario usuario = usuarioRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuário autenticado não encontrado."
                ));

        if (!usuario.isAtivo()) {

            throw new AccessDeniedException(
                    "A conta do usuário está desativada."
            );
        }

        return usuario;
    }

    // ==================================================
    // VALIDAÇÕES
    // ==================================================

    private void validarUsuarioLeitor(Usuario usuario) {

        if (usuario.getTipoUsuario() != TipoUsuario.LEITOR) {

            throw new RequestValidationException(
                    "tipoUsuario",
                    "Somente usuários do tipo LEITOR podem possuir dados de leitor."
            );
        }

        if (!usuario.isAtivo()) {

            throw new RequestValidationException(
                    "usuario",
                    "Não é possível cadastrar dados para um usuário inativo."
            );
        }
    }

    private void validarPermissaoAcesso(Long idUsuario) {

        Usuario autenticado = obterUsuarioAutenticado();

        if (autenticado.getTipoUsuario() == TipoUsuario.ADMIN
                || autenticado.getTipoUsuario() == TipoUsuario.BIBLIOTECARIO) {

            return;
        }

        if (autenticado.getTipoUsuario() == TipoUsuario.LEITOR
                && autenticado.getIdUsuario().equals(idUsuario)) {

            return;
        }

        throw new AccessDeniedException(
                "Você não possui permissão para acessar os dados deste leitor."
        );
    }

    private void validarBloqueio(String motivo, LocalDate ate) {

        if (motivo == null || motivo.isBlank()) {

            throw new RequestValidationException(
                    "motivo",
                    "O motivo do bloqueio é obrigatório."
            );
        }

        if (motivo.length() > 255) {

            throw new RequestValidationException(
                    "motivo",
                    "O motivo deve ter no máximo 255 caracteres."
            );
        }

        if (ate == null
                || ate.isBefore(
                LocalDate.now(ZoneId.of("America/Fortaleza"))
        )) {

            throw new RequestValidationException(
                    "ate",
                    "A data final do bloqueio deve ser hoje ou uma data futura."
            );
        }
    }

    private void validarDadosResponsavel(DadosLeitor dadosLeitor) {

        if (dadosLeitor.getNomeResponsavel() == null
                || dadosLeitor.getNomeResponsavel().isBlank()) {

            throw new RequestValidationException(
                    "nomeResponsavel",
                    "O nome do responsável é obrigatório para registrar o consentimento."
            );
        }

        if (dadosLeitor.getContatoResponsavel() == null
                || dadosLeitor.getContatoResponsavel().isBlank()) {

            throw new RequestValidationException(
                    "contatoResponsavel",
                    "O contato do responsável é obrigatório para registrar o consentimento."
            );
        }
    }
}