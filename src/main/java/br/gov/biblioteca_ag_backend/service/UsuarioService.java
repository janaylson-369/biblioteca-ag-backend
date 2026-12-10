package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.usuario.*;
import br.gov.biblioteca_ag_backend.enums.TipoUsuario;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;

import br.gov.biblioteca_ag_backend.model.Usuario;

import br.gov.biblioteca_ag_backend.repository.DadosLeitorRepository;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;

import br.gov.biblioteca_ag_backend.security.UsuarioUserDetails;
import br.gov.biblioteca_ag_backend.validation.PaginacaoValidator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Service
public class UsuarioService implements UserDetailsService {

    private static final String VERSAO_POLITICA_PRIVACIDADE = "v1.0";

    private static final int LIMITE_BYTES_SENHA = 72;
    private static final int TAMANHO_MINIMO_SENHA = 5;

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of(
                    "idUsuario",
                    "nome",
                    "email",
                    "tipoUsuario"
            );

    private final UsuarioRepository usuarioRepository;
    private final DadosLeitorRepository dadosLeitorRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            DadosLeitorRepository dadosLeitorRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.dadosLeitorRepository = dadosLeitorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==================================================
    // CONSULTAS
    // ==================================================

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public Page<UsuarioRespostaDTO> listarTodos(
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "idUsuario"
        );

        return usuarioRepository.findByAtivoTrue(paginacao)
                .map(UsuarioRespostaDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public UsuarioResumoDTO buscarPorId(Long id) {

        Usuario autenticado = obterUsuarioAutenticado();

        if (autenticado.getTipoUsuario() == TipoUsuario.LEITOR
                && !autenticado.getIdUsuario().equals(id)) {

            throw new AccessDeniedException(
                    "Você não possui permissão para consultar outro usuário."
            );
        }

        Usuario usuario = obterUsuario(id);

        return UsuarioResumoDTO.fromEntity(usuario);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public Page<UsuarioRespostaDTO> buscarPorNome(
            String nome,
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "idUsuario"
        );

        return usuarioRepository
                .findByAtivoTrueAndNomeStartingWithIgnoreCase(
                        nome,
                        paginacao
                )
                .map(UsuarioRespostaDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public Page<UsuarioRespostaDTO> buscarPorTipo(
            TipoUsuario tipoUsuario,
            Pageable pageable
    ) {

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "idUsuario"
        );

        return usuarioRepository
                .findByAtivoTrueAndTipoUsuario(
                        tipoUsuario,
                        paginacao
                )
                .map(UsuarioRespostaDTO::fromEntity);
    }

    // ==================================================
    // CADASTRO
    // ==================================================

    @Transactional
    public UsuarioRespostaDTO cadastrar(CriarUsuarioDTO dto) {

        Usuario usuario = criarUsuario(
                dto,
                TipoUsuario.LEITOR
        );

        usuario.registrarAceitePrivacidade(
                VERSAO_POLITICA_PRIVACIDADE
        );

        Usuario salvo = usuarioRepository.save(usuario);

        return UsuarioRespostaDTO.fromEntity(salvo);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioRespostaDTO cadastrarComTipo(
            CriarUsuarioDTO dto,
            TipoUsuario tipoUsuario
    ) {

        if (tipoUsuario != TipoUsuario.ADMIN
                && tipoUsuario != TipoUsuario.BIBLIOTECARIO) {

            throw new RequestValidationException(
                    "tipoUsuario",
                    "O perfil deve ser ADMIN ou BIBLIOTECARIO."
            );
        }

        Usuario usuario = criarUsuario(dto, tipoUsuario);

        Usuario salvo = usuarioRepository.save(usuario);

        return UsuarioRespostaDTO.fromEntity(salvo);
    }

    // ==================================================
    // ATUALIZAÇÃO
    // ==================================================

    @Transactional
    public UsuarioRespostaDTO atualizarCompleto(
            Long id,
            AtualizarUsuarioCompletoDTO dto
    ) {

        Usuario usuario = obterUsuario(id);

        validarPermissaoGerenciamento(usuario);

        validarEmail(dto.email(), id);

        usuario.setNome(dto.nome());
        usuario.setEmail(dto.email());
        usuario.setTelefone(dto.telefone());

        return UsuarioRespostaDTO.fromEntity(usuario);
    }

    @Transactional
    public UsuarioRespostaDTO atualizar(
            Long id,
            AtualizarUsuarioDTO dto
    ) {

        Usuario usuario = obterUsuario(id);

        validarPermissaoGerenciamento(usuario);

        if (dto.nome() != null) {

            if (dto.nome().isBlank()) {

                throw new RequestValidationException(
                        "nome",
                        "O nome não pode ficar em branco."
                );
            }

            usuario.setNome(dto.nome());
        }

        if (dto.email() != null) {

            validarEmail(dto.email(), id);

            usuario.setEmail(dto.email());
        }

        if (dto.telefone() != null) {
            usuario.setTelefone(dto.telefone());
        }

        return UsuarioRespostaDTO.fromEntity(usuario);
    }

    // ==================================================
    // ALTERAÇÃO DE SENHA
    // ==================================================

    @Transactional
    @PreAuthorize("isAuthenticated()")
    public void alterarSenha(
            String senhaAtual,
            String novaSenha
    ) {

        Usuario usuario = obterUsuarioAutenticado();

        if (senhaAtual == null || senhaAtual.isBlank()) {

            throw new RequestValidationException(
                    "senhaAtual",
                    "A senha atual é obrigatória."
            );
        }

        if (senhaAtual.getBytes(StandardCharsets.UTF_8).length
                > LIMITE_BYTES_SENHA) {

            throw new RequestValidationException(
                    "senhaAtual",
                    "A senha atual está incorreta."
            );
        }

        if (!passwordEncoder.matches(
                senhaAtual,
                usuario.getSenhaHash()
        )) {

            throw new RequestValidationException(
                    "senhaAtual",
                    "A senha atual está incorreta."
            );
        }

        validarTamanhoSenha(novaSenha, "novaSenha");

        if (passwordEncoder.matches(
                novaSenha,
                usuario.getSenhaHash()
        )) {

            throw new RequestValidationException(
                    "novaSenha",
                    "A nova senha deve ser diferente da senha atual."
            );
        }

        String novoHash = passwordEncoder.encode(novaSenha);

        usuario.alterarSenha(novoHash);
    }

    // ==================================================
    // EXCLUSÃO
    // ==================================================

    @Transactional
    public void excluir(Long id) {

        Usuario usuario = obterUsuario(id);

        validarPermissaoGerenciamento(usuario);

        if (usuario.getDadosLeitor() != null) {

            dadosLeitorRepository.delete(
                    usuario.getDadosLeitor()
            );
        }

        usuarioRepository.delete(usuario);
    }

    // ==================================================
    // AUTENTICAÇÃO
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(
            String username
    ) throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository
                .findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado."
                ));

        return new UsuarioUserDetails(usuario);
    }

    // ==================================================
    // BUSCA DE ENTIDADES
    // ==================================================

    private Usuario obterUsuario(Long id) {

        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id usuario",
                        String.format(
                                "Usuário de id %d inexistente.",
                                id
                        )
                ));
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
    // CRIAÇÃO DE USUÁRIOS
    // ==================================================

    private Usuario criarUsuario(
            CriarUsuarioDTO dto,
            TipoUsuario tipoUsuario
    ) {

        validarEmail(dto.email(), null);

        validarTamanhoSenha(
                dto.senha_normal(),
                "senha_normal"
        );

        String senhaHash =
                passwordEncoder.encode(dto.senha_normal());

        Usuario usuario = new Usuario();

        usuario.setNome(dto.nome());
        usuario.setEmail(dto.email());
        usuario.setTelefone(dto.telefone());
        usuario.setSenhaHash(senhaHash);
        usuario.setTipoUsuario(tipoUsuario);
        usuario.setAtivo(true);

        return usuario;
    }

    // ==================================================
    // VALIDAÇÕES
    // ==================================================

    private void validarEmail(
            String email,
            Long idUsuario
    ) {

        if (email == null || email.isBlank()) {

            throw new RequestValidationException(
                    "email",
                    "O e-mail é obrigatório."
            );
        }

        boolean emailExistente;

        if (idUsuario == null) {

            emailExistente =
                    usuarioRepository.existsByEmail(email);

        } else {

            emailExistente =
                    usuarioRepository.existsByEmailAndIdUsuarioNot(
                            email,
                            idUsuario
                    );
        }

        if (emailExistente) {

            throw new ResourceAlreadyExistsException(
                    "email",
                    "Já existe um usuário cadastrado com esse e-mail."
            );
        }
    }

    private void validarTamanhoSenha(
            String senha,
            String campo
    ) {

        if (senha == null || senha.isBlank()) {

            throw new RequestValidationException(
                    campo,
                    "A senha é obrigatória."
            );
        }

        if (senha.length() < TAMANHO_MINIMO_SENHA) {

            throw new RequestValidationException(
                    campo,
                    "A senha deve possuir pelo menos "
                            + TAMANHO_MINIMO_SENHA
                            + " caracteres."
            );
        }

        if (senha.getBytes(StandardCharsets.UTF_8).length
                > LIMITE_BYTES_SENHA) {

            throw new RequestValidationException(
                    campo,
                    "A senha não pode ultrapassar "
                            + LIMITE_BYTES_SENHA
                            + " bytes."
            );
        }
    }

    private void validarPermissaoGerenciamento(
            Usuario usuario
    ) {

        Usuario autenticado = obterUsuarioAutenticado();

        if (autenticado.getTipoUsuario() == TipoUsuario.ADMIN) {
            return;
        }

        if (autenticado.getTipoUsuario() == TipoUsuario.BIBLIOTECARIO
                && usuario.getTipoUsuario() == TipoUsuario.LEITOR) {

            return;
        }

        throw new AccessDeniedException(
                "Você não possui permissão para gerenciar este usuário."
        );
    }
}