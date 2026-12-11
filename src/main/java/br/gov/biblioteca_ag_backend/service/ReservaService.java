package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.reserva.CriarReservaDTO;
import br.gov.biblioteca_ag_backend.dto.reserva.ReservaCompletoDTO;
import br.gov.biblioteca_ag_backend.dto.reserva.ReservaRespostaDTO;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;
import br.gov.biblioteca_ag_backend.enums.StatusExemplar;
import br.gov.biblioteca_ag_backend.enums.StatusReserva;
import br.gov.biblioteca_ag_backend.enums.TipoUsuario;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;

import br.gov.biblioteca_ag_backend.model.Livro;
import br.gov.biblioteca_ag_backend.model.Reserva;
import br.gov.biblioteca_ag_backend.model.Usuario;

import br.gov.biblioteca_ag_backend.repository.EmprestimoRepository;
import br.gov.biblioteca_ag_backend.repository.ExemplarRepository;
import br.gov.biblioteca_ag_backend.repository.LivroRepository;
import br.gov.biblioteca_ag_backend.repository.ReservaRepository;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;

import br.gov.biblioteca_ag_backend.validation.PaginacaoValidator;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

@Service
public class ReservaService {

    private static final int LIMITE_RESERVAS_ATIVAS = 3;

    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Fortaleza");

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of(
                    "id",
                    "dataReserva",
                    "status"
            );

    private static final List<StatusEmprestimo> STATUS_EMPRESTIMOS_ABERTOS =
            List.of(
                    StatusEmprestimo.EM_ANDAMENTO,
                    StatusEmprestimo.ATRASADO
            );

    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final LivroRepository livroRepository;
    private final ExemplarRepository exemplarRepository;
    private final EmprestimoRepository emprestimoRepository;

    private final long prazoReservaHoras;

    public ReservaService(
            ReservaRepository reservaRepository,
            UsuarioRepository usuarioRepository,
            LivroRepository livroRepository,
            ExemplarRepository exemplarRepository,
            EmprestimoRepository emprestimoRepository,

            @Value("${app.reservas.prazo-horas:48}")
            long prazoReservaHoras
    ) {

        if (prazoReservaHoras <= 0) {

            throw new IllegalArgumentException(
                    "O prazo de reserva deve ser maior que zero."
            );
        }

        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.livroRepository = livroRepository;
        this.exemplarRepository = exemplarRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.prazoReservaHoras = prazoReservaHoras;
    }

    // ==================================================
    // CONSULTAS
    // ==================================================

    @Transactional(readOnly = true)
    public Page<ReservaRespostaDTO> listarTodos(
            Pageable pageable
    ) {

        return buscar(
                null,
                null,
                null,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public ReservaCompletoDTO buscarPorId(Long id) {

        Reserva reserva = obterReserva(id);

        validarPermissaoAcesso(
                reserva.getUsuario().getIdUsuario()
        );

        return ReservaCompletoDTO.fromEntity(reserva);
    }

    @Transactional(readOnly = true)
    public Page<ReservaRespostaDTO> buscar(
            Long idUsuario,
            Long idLivro,
            StatusReserva status,
            Pageable pageable
    ) {

        Usuario autenticado = obterUsuarioAutenticado();

        if (autenticado.getTipoUsuario() == TipoUsuario.LEITOR) {

            if (idUsuario != null
                    && !autenticado.getIdUsuario().equals(idUsuario)) {

                throw new AccessDeniedException(
                        "Você não possui permissão para consultar reservas de outro usuário."
                );
            }

            idUsuario = autenticado.getIdUsuario();

        } else if (!possuiPerfilAdministrativo(autenticado)) {

            throw new AccessDeniedException(
                    "Você não possui permissão para consultar reservas."
            );
        }

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return reservaRepository
                .buscarComFiltros(
                        idUsuario,
                        idLivro,
                        status,
                        paginacao
                )
                .map(ReservaRespostaDTO::fromEntity);
    }

    // ==================================================
    // CADASTRO
    // ==================================================

    @Transactional
    public ReservaRespostaDTO cadastrar(
            CriarReservaDTO dto
    ) {

        validarPermissaoAcesso(dto.id_usuario());

        Usuario usuario = obterUsuario(dto.id_usuario());

        Livro livro = obterLivro(dto.id_livro());

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);

        LocalDateTime limiteExpiracao =
                agora.minusHours(prazoReservaHoras);

        validarUsuario(usuario);

        validarLimiteReservas(
                usuario,
                limiteExpiracao
        );

        validarReservaExistente(
                usuario,
                livro,
                limiteExpiracao
        );

        validarEmprestimoAtrasado(usuario, agora);

        validarLivroJaEmprestado(usuario, livro);

        validarDisponibilidade(
                livro,
                limiteExpiracao
        );

        Reserva reserva = new Reserva();

        reserva.setLivro(livro);
        reserva.setUsuario(usuario);
        reserva.setStatus(StatusReserva.ATIVA);
        reserva.setDataReserva(agora);

        Reserva salva = reservaRepository.save(reserva);

        return ReservaRespostaDTO.fromEntity(salva);
    }

    // ==================================================
    // CANCELAMENTO
    // ==================================================

    @Transactional
    public ReservaRespostaDTO cancelar(Long idReserva) {

        Reserva reserva = obterReserva(idReserva);

        validarPermissaoAcesso(
                reserva.getUsuario().getIdUsuario()
        );

        if (reserva.getStatus() != StatusReserva.ATIVA) {

            throw new RequestValidationException(
                    "status",
                    "Somente reservas ativas podem ser canceladas."
            );
        }

        LocalDateTime limiteExpiracao =
                LocalDateTime.now(FUSO_HORARIO)
                        .minusHours(prazoReservaHoras);

        if (!reserva.getDataReserva().isAfter(limiteExpiracao)) {

            throw new RequestValidationException(
                    "reserva",
                    "O prazo de validade da reserva já expirou."
            );
        }

        reserva.cancelar();

        return ReservaRespostaDTO.fromEntity(reserva);
    }

    // ==================================================
    // EXPIRAÇÃO AUTOMÁTICA
    // ==================================================

    @Scheduled(
            fixedDelayString =
                    "${app.reservas.intervalo-expiracao-ms:60000}"
    )
    @Transactional
    public void expirarReservas() {

        LocalDateTime limiteExpiracao =
                LocalDateTime.now(FUSO_HORARIO)
                        .minusHours(prazoReservaHoras);

        List<Reserva> reservasExpiradas =
                reservaRepository
                        .findByStatusAndDataReservaLessThanEqual(
                                StatusReserva.ATIVA,
                                limiteExpiracao
                        );

        for (Reserva reserva : reservasExpiradas) {

            reserva.expirar();
        }
    }

    // ==================================================
    // BUSCA DE ENTIDADES
    // ==================================================

    private Reserva obterReserva(Long id) {

        return reservaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id reserva",
                        String.format(
                                "Reserva de id %d inexistente.",
                                id
                        )
                ));
    }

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

    private Livro obterLivro(Long id) {

        return livroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id livro",
                        String.format(
                                "Livro de id %d inexistente.",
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
    // VALIDAÇÕES DE SEGURANÇA
    // ==================================================

    private boolean possuiPerfilAdministrativo(
            Usuario usuario
    ) {

        return usuario.getTipoUsuario() == TipoUsuario.ADMIN
                || usuario.getTipoUsuario() == TipoUsuario.BIBLIOTECARIO;
    }

    private void validarPermissaoAcesso(Long idUsuario) {

        Usuario autenticado = obterUsuarioAutenticado();

        if (possuiPerfilAdministrativo(autenticado)) {
            return;
        }

        if (autenticado.getTipoUsuario() == TipoUsuario.LEITOR
                && autenticado.getIdUsuario().equals(idUsuario)) {

            return;
        }

        throw new AccessDeniedException(
                "Você não possui permissão para acessar esta reserva."
        );
    }

    // ==================================================
    // VALIDAÇÕES DE NEGÓCIO
    // ==================================================

    private void validarUsuario(Usuario usuario) {

        if (!usuario.isAtivo()) {

            throw new RequestValidationException(
                    "usuario",
                    "Usuários inativos não podem realizar reservas."
            );
        }

        if (usuario.getTipoUsuario() != TipoUsuario.LEITOR) {

            throw new RequestValidationException(
                    "tipoUsuario",
                    "Somente leitores podem possuir reservas."
            );
        }

        if (usuario.getDadosLeitor() == null) {

            throw new RequestValidationException(
                    "dados leitor",
                    "O usuário não possui dados de leitor cadastrados."
            );
        }

        if (usuario.getDadosLeitor().estaBloqueado()) {

            throw new RequestValidationException(
                    "usuario bloqueado",
                    "O usuário está bloqueado e não pode realizar reservas."
            );
        }
    }

    private void validarLimiteReservas(
            Usuario usuario,
            LocalDateTime limiteExpiracao
    ) {

        long quantidade = reservaRepository
                .countByStatusAndUsuario_IdUsuarioAndDataReservaAfter(
                        StatusReserva.ATIVA,
                        usuario.getIdUsuario(),
                        limiteExpiracao
                );

        if (quantidade >= LIMITE_RESERVAS_ATIVAS) {

            throw new RequestValidationException(
                    "limite reserva",
                    "O usuário já possui o limite de três reservas ativas."
            );
        }
    }

    private void validarReservaExistente(
            Usuario usuario,
            Livro livro,
            LocalDateTime limiteExpiracao
    ) {

        boolean existe = reservaRepository
                .existsByUsuario_IdUsuarioAndLivro_IdAndStatusAndDataReservaAfter(
                        usuario.getIdUsuario(),
                        livro.getId(),
                        StatusReserva.ATIVA,
                        limiteExpiracao
                );

        if (existe) {

            throw new ResourceAlreadyExistsException(
                    "reserva",
                    "O usuário já possui uma reserva ativa para este livro."
            );
        }
    }

    private void validarDisponibilidade(
            Livro livro,
            LocalDateTime limiteExpiracao
    ) {

        long exemplaresDisponiveis = exemplarRepository
                .countByLivro_IdAndStatus(
                        livro.getId(),
                        StatusExemplar.DISPONIVEL
                );

        long reservasAtivas = reservaRepository
                .countByLivro_IdAndStatusAndDataReservaAfter(
                        livro.getId(),
                        StatusReserva.ATIVA,
                        limiteExpiracao
                );

        if (exemplaresDisponiveis <= reservasAtivas) {

            throw new RequestValidationException(
                    "disponibilidade",
                    "Não existem exemplares disponíveis para novas reservas."
            );
        }
    }

    private void validarLivroJaEmprestado(
            Usuario usuario,
            Livro livro
    ) {

        boolean possuiEmprestimo = emprestimoRepository
                .existsByUsuario_IdUsuarioAndExemplar_Livro_IdAndStatusIn(
                        usuario.getIdUsuario(),
                        livro.getId(),
                        STATUS_EMPRESTIMOS_ABERTOS
                );

        if (possuiEmprestimo) {

            throw new RequestValidationException(
                    "emprestimo",
                    "O usuário já possui um exemplar deste livro emprestado."
            );
        }
    }

    private void validarEmprestimoAtrasado(
            Usuario usuario,
            LocalDateTime agora
    ) {

        boolean possuiAtraso = emprestimoRepository
                .existeEmprestimoAtrasado(
                        usuario.getIdUsuario(),
                        agora
                );

        if (possuiAtraso) {

            throw new RequestValidationException(
                    "emprestimo atrasado",
                    "Usuários com empréstimos atrasados não podem realizar reservas."
            );
        }
    }
}