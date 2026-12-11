package br.gov.biblioteca_ag_backend.service;

import br.gov.biblioteca_ag_backend.dto.emprestimo.CriarEmprestimoDTO;
import br.gov.biblioteca_ag_backend.dto.emprestimo.CriarEmprestimoComReservaDTO;
import br.gov.biblioteca_ag_backend.dto.emprestimo.EmprestimoCompletoDTO;
import br.gov.biblioteca_ag_backend.dto.emprestimo.EmprestimoRespostaDTO;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;
import br.gov.biblioteca_ag_backend.enums.StatusExemplar;
import br.gov.biblioteca_ag_backend.enums.StatusReserva;
import br.gov.biblioteca_ag_backend.enums.TipoUsuario;

import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceNotFoundException;
import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;

import br.gov.biblioteca_ag_backend.model.DadosLeitor;
import br.gov.biblioteca_ag_backend.model.Emprestimo;
import br.gov.biblioteca_ag_backend.model.Exemplar;
import br.gov.biblioteca_ag_backend.model.Reserva;
import br.gov.biblioteca_ag_backend.model.Usuario;

import br.gov.biblioteca_ag_backend.repository.EmprestimoRepository;
import br.gov.biblioteca_ag_backend.repository.ExemplarRepository;
import br.gov.biblioteca_ag_backend.repository.ReservaRepository;
import br.gov.biblioteca_ag_backend.repository.UsuarioRepository;

import br.gov.biblioteca_ag_backend.validation.PaginacaoValidator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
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
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class EmprestimoService {

    private static final int LIMITE_EMPRESTIMOS = 3;

    private static final long PRAZO_MINIMO_DIAS = 3;
    private static final long PRAZO_MAXIMO_DIAS = 30;

    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Fortaleza");

    private static final List<StatusEmprestimo> STATUS_ABERTOS =
            List.of(
                    StatusEmprestimo.EM_ANDAMENTO,
                    StatusEmprestimo.ATRASADO
            );

    private static final Set<String> CAMPOS_ORDENACAO =
            Set.of(
                    "id",
                    "dataEmprestimo",
                    "dataPrevisaoDevolucao",
                    "dataDevolucaoReal",
                    "status",
                    "quantidadeRenovacoes"
            );

    private final EmprestimoRepository emprestimoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ExemplarRepository exemplarRepository;
    private final ReservaRepository reservaRepository;

    private final long prazoReservaHoras;
    private final long diasBloqueioAtraso;
    private final int limiteRenovacoes;
    private final long prazoTotalMaximoDias;

    public EmprestimoService(
            EmprestimoRepository emprestimoRepository,
            UsuarioRepository usuarioRepository,
            ExemplarRepository exemplarRepository,
            ReservaRepository reservaRepository,

            @Value("${app.reservas.prazo-horas:48}")
            long prazoReservaHoras,

            @Value("${app.emprestimos.bloqueio-dias:7}")
            long diasBloqueioAtraso,

            @Value("${app.emprestimos.limite-renovacoes:2}")
            int limiteRenovacoes,

            @Value("${app.emprestimos.prazo-total-maximo-dias:60}")
            long prazoTotalMaximoDias
    ) {

        if (prazoReservaHoras <= 0
                || diasBloqueioAtraso <= 0
                || limiteRenovacoes < 0
                || prazoTotalMaximoDias < PRAZO_MAXIMO_DIAS) {

            throw new IllegalArgumentException(
                    "Configuração de empréstimos inválida."
            );
        }

        this.emprestimoRepository = emprestimoRepository;
        this.usuarioRepository = usuarioRepository;
        this.exemplarRepository = exemplarRepository;
        this.reservaRepository = reservaRepository;

        this.prazoReservaHoras = prazoReservaHoras;
        this.diasBloqueioAtraso = diasBloqueioAtraso;
        this.limiteRenovacoes = limiteRenovacoes;
        this.prazoTotalMaximoDias = prazoTotalMaximoDias;
    }

    // ==================================================
    // CONSULTAS
    // ==================================================

    @Transactional(readOnly = true)
    public Page<EmprestimoRespostaDTO> listarTodos(
            Pageable pageable
    ) {

        Long idUsuario = obterIdUsuarioParaConsulta();

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        Page<Emprestimo> emprestimos = idUsuario == null
                ? emprestimoRepository.findAll(paginacao)
                : emprestimoRepository.findByUsuarioIdUsuario(
                idUsuario, paginacao
        );

        return emprestimos.map(EmprestimoRespostaDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public EmprestimoCompletoDTO buscarPorId(Long id) {

        Emprestimo emprestimo = obterEmprestimo(id);

        validarPermissaoAcesso(
                emprestimo.getUsuario().getIdUsuario()
        );

        return EmprestimoCompletoDTO.fromEntity(emprestimo);
    }

    @Transactional(readOnly = true)
    public Page<EmprestimoCompletoDTO> listarPorUsuario(
            Long idUsuario,
            Pageable pageable
    ) {

        validarPermissaoAcesso(idUsuario);

        obterUsuario(idUsuario);

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return emprestimoRepository
                .findByUsuarioIdUsuario(idUsuario, paginacao)
                .map(EmprestimoCompletoDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<EmprestimoCompletoDTO> listarEmAndamento(
            Pageable pageable
    ) {

        Long idUsuario = obterIdUsuarioParaConsulta();

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        return emprestimoRepository
                .buscarAbertos(idUsuario, STATUS_ABERTOS, paginacao)
                .map(EmprestimoCompletoDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<EmprestimoCompletoDTO> listarAtrasados(
            Pageable pageable
    ) {

        Long idUsuario = obterIdUsuarioParaConsulta();

        Pageable paginacao = PaginacaoValidator.validar(
                pageable,
                CAMPOS_ORDENACAO,
                "id"
        );

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);

        return emprestimoRepository
                .buscarAtrasados(idUsuario, agora, paginacao)
                .map(EmprestimoCompletoDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public EmprestimoCompletoDTO buscarAtivoPorExemplar(
            Long idExemplar
    ) {

        obterExemplar(idExemplar);

        Emprestimo emprestimo = emprestimoRepository
                .findByExemplar_IdAndStatusIn(
                        idExemplar,
                        STATUS_ABERTOS
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "emprestimo",
                        "O exemplar não possui empréstimo aberto."
                ));

        validarPermissaoAcesso(
                emprestimo.getUsuario().getIdUsuario()
        );

        return EmprestimoCompletoDTO.fromEntity(emprestimo);
    }

    @Transactional(readOnly = true)
    public EmprestimoCompletoDTO buscarAtivoPorTombamento(
            String nTombamento
    ) {

        if (nTombamento == null || nTombamento.isBlank()) {

            throw new RequestValidationException(
                    "nTombamento",
                    "O número de tombamento é obrigatório."
            );
        }

        Emprestimo emprestimo = emprestimoRepository
                .buscarAtivoPorTombamento(
                        nTombamento,
                        STATUS_ABERTOS
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "emprestimo",
                        "Não existe empréstimo aberto para este tombamento."
                ));

        validarPermissaoAcesso(
                emprestimo.getUsuario().getIdUsuario()
        );

        return EmprestimoCompletoDTO.fromEntity(emprestimo);
    }

    // ==================================================
    // CADASTRO SEM RESERVA
    // ==================================================

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public EmprestimoCompletoDTO cadastrarSemReserva(
            CriarEmprestimoDTO dto
    ) {

        validarPermissaoAdministrativa();

        validarDiasEmprestimo(dto.diasEmprestimo());

        Usuario usuario = obterUsuario(dto.id_usuario());

        Exemplar exemplar = obterExemplar(dto.id_exemplar());

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);

        validarUsuarioParaEmprestimo(usuario);

        validarLimiteEmprestimos(usuario.getIdUsuario());

        validarEmprestimosAtrasados(usuario, agora);

        validarExemplarDisponivel(exemplar);

        validarEmprestimoExistente(usuario, exemplar);

        validarDisponibilidadeSemReserva(exemplar, agora);

        Emprestimo emprestimo = criarEmprestimo(
                usuario,
                exemplar,
                dto.diasEmprestimo(),
                agora
        );

        exemplar.atualizarStatus(
                StatusExemplar.EMPRESTADO
        );

        Emprestimo salvo =
                emprestimoRepository.save(emprestimo);

        return EmprestimoCompletoDTO.fromEntity(salvo);
    }

    // ==================================================
    // CADASTRO COM RESERVA
    // ==================================================

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public EmprestimoCompletoDTO cadastrarComReserva(
            CriarEmprestimoComReservaDTO dto
    ) {

        validarPermissaoAdministrativa();

        validarDiasEmprestimo(dto.diasEmprestimo());

        Reserva reserva = obterReserva(dto.id_reserva());

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);

        validarReserva(reserva, agora);

        Usuario usuario = reserva.getUsuario();

        Exemplar exemplar = obterExemplar(dto.id_exemplar());

        validarUsuarioParaEmprestimo(usuario);

        validarLimiteEmprestimos(usuario.getIdUsuario());

        validarEmprestimosAtrasados(usuario, agora);

        validarExemplarDaReserva(exemplar, reserva);

        validarExemplarDisponivel(exemplar);

        validarEmprestimoExistente(usuario, exemplar);

        Emprestimo emprestimo = criarEmprestimo(
                usuario,
                exemplar,
                dto.diasEmprestimo(),
                agora
        );

        emprestimo.setReserva(reserva);

        reserva.setEmprestimo(emprestimo);
        reserva.marcarAtendida();

        exemplar.atualizarStatus(
                StatusExemplar.EMPRESTADO
        );

        Emprestimo salvo =
                emprestimoRepository.save(emprestimo);

        return EmprestimoCompletoDTO.fromEntity(salvo);
    }

    // ==================================================
    // DEVOLUÇÃO
    // ==================================================

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO')")
    public EmprestimoCompletoDTO devolver(Long id) {

        validarPermissaoAdministrativa();

        Emprestimo emprestimo = obterEmprestimo(id);

        if (!emprestimo.estaAberto()) {

            throw new RequestValidationException(
                    "status",
                    "Somente empréstimos abertos podem ser devolvidos."
            );
        }

        boolean devolucaoAtrasada =
                emprestimo.verificarAtraso();

        emprestimo.registrarDevolucao();

        if (devolucaoAtrasada) {

            aplicarBloqueioPorAtraso(
                    emprestimo.getUsuario()
            );
        }

        return EmprestimoCompletoDTO.fromEntity(emprestimo);
    }

    // ==================================================
    // RENOVAÇÃO
    // ==================================================

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','BIBLIOTECARIO','LEITOR')")
    public EmprestimoCompletoDTO renovar(
            Long id,
            long diasAdicionais
    ) {

        Emprestimo emprestimo = obterEmprestimo(id);

        Usuario usuario = emprestimo.getUsuario();

        validarPermissaoAcesso(usuario.getIdUsuario());

        LocalDateTime agora = LocalDateTime.now(FUSO_HORARIO);

        validarUsuarioParaEmprestimo(usuario);

        validarRenovacao(
                emprestimo,
                diasAdicionais,
                agora
        );

        validarEmprestimosAtrasados(usuario, agora);

        validarReservasDeOutrosUsuarios(
                emprestimo,
                agora
        );

        emprestimo.renovar(diasAdicionais);

        emprestimo.setQuantidadeRenovacoes(
                emprestimo.getQuantidadeRenovacoes() + 1
        );

        return EmprestimoCompletoDTO.fromEntity(emprestimo);
    }

    // ==================================================
    // ATUALIZAÇÃO AUTOMÁTICA DE ATRASOS
    // ==================================================

    @Scheduled(
            fixedDelayString =
                    "${app.emprestimos.intervalo-atrasos-ms:60000}"
    )
    @Transactional
    public void atualizarEmprestimosAtrasados() {

        emprestimoRepository.atualizarStatusAtrasados(
                StatusEmprestimo.EM_ANDAMENTO,
                StatusEmprestimo.ATRASADO,
                LocalDateTime.now(FUSO_HORARIO)
        );
    }

    // ==================================================
    // CRIAÇÃO DE ENTIDADES
    // ==================================================

    private Emprestimo criarEmprestimo(
            Usuario usuario,
            Exemplar exemplar,
            long diasEmprestimo,
            LocalDateTime agora
    ) {

        Emprestimo emprestimo = new Emprestimo();

        emprestimo.setUsuario(usuario);
        emprestimo.setExemplar(exemplar);
        emprestimo.setStatus(StatusEmprestimo.EM_ANDAMENTO);
        emprestimo.setDataEmprestimo(agora);

        emprestimo.setDataPrevisaoDevolucao(
                agora.plusDays(diasEmprestimo)
        );

        emprestimo.setQuantidadeRenovacoes(0);

        return emprestimo;
    }

    // ==================================================
    // BLOQUEIO POR ATRASO
    // ==================================================

    private void aplicarBloqueioPorAtraso(Usuario usuario) {

        DadosLeitor dadosLeitor = usuario.getDadosLeitor();

        if (dadosLeitor == null) {
            return;
        }

        LocalDate hoje = LocalDate.now(FUSO_HORARIO);

        LocalDate bloqueioAte = hoje.plusDays(
                diasBloqueioAtraso - 1
        );

        if (dadosLeitor.estaBloqueado()
                && dadosLeitor.getBloqueioAte() != null
                && dadosLeitor.getBloqueioAte()
                .isAfter(bloqueioAte)) {

            return;
        }

        dadosLeitor.aplicarBloqueio(
                "Devolução de empréstimo em atraso.",
                bloqueioAte
        );
    }

    // ==================================================
    // VALIDAÇÕES DE NEGÓCIO
    // ==================================================

    private void validarUsuarioParaEmprestimo(
            Usuario usuario
    ) {

        if (!usuario.isAtivo()) {

            throw new RequestValidationException(
                    "usuario",
                    "O usuário está desativado."
            );
        }

        if (usuario.getTipoUsuario() != TipoUsuario.LEITOR) {

            throw new RequestValidationException(
                    "tipoUsuario",
                    "Somente leitores podem possuir empréstimos."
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
                    "O usuário está bloqueado."
            );
        }
    }

    private void validarLimiteEmprestimos(Long idUsuario) {

        long quantidade = emprestimoRepository
                .countByUsuario_IdUsuarioAndStatusIn(
                        idUsuario,
                        STATUS_ABERTOS
                );

        if (quantidade >= LIMITE_EMPRESTIMOS) {

            throw new RequestValidationException(
                    "limite emprestimos",
                    "O usuário já possui três empréstimos abertos."
            );
        }
    }

    private void validarDiasEmprestimo(Long dias) {

        if (dias == null
                || dias < PRAZO_MINIMO_DIAS
                || dias > PRAZO_MAXIMO_DIAS) {

            throw new RequestValidationException(
                    "diasEmprestimo",
                    "O período de empréstimo deve ser entre 3 e 30 dias."
            );
        }
    }

    private void validarEmprestimosAtrasados(
            Usuario usuario,
            LocalDateTime agora
    ) {

        boolean possuiAtrasos = emprestimoRepository
                .existeEmprestimoAtrasado(
                        usuario.getIdUsuario(),
                        agora
                );

        if (possuiAtrasos) {

            throw new RequestValidationException(
                    "emprestimo atrasado",
                    "O usuário possui empréstimos atrasados."
            );
        }
    }

    private void validarExemplarDisponivel(
            Exemplar exemplar
    ) {

        if (!exemplar.estaDisponivel()) {

            throw new RequestValidationException(
                    "exemplar",
                    "O exemplar não está disponível."
            );
        }
    }

    private void validarEmprestimoExistente(
            Usuario usuario,
            Exemplar exemplar
    ) {

        boolean existe = emprestimoRepository
                .existsByUsuario_IdUsuarioAndExemplar_Livro_IdAndStatusIn(
                        usuario.getIdUsuario(),
                        exemplar.getLivro().getId(),
                        STATUS_ABERTOS
                );

        if (existe) {

            throw new ResourceAlreadyExistsException(
                    "emprestimo",
                    "O usuário já possui um empréstimo aberto deste livro."
            );
        }
    }

    private void validarDisponibilidadeSemReserva(
            Exemplar exemplar,
            LocalDateTime agora
    ) {

        Long idLivro = exemplar.getLivro().getId();

        LocalDateTime limiteExpiracao =
                agora.minusHours(prazoReservaHoras);

        long exemplaresDisponiveis = exemplarRepository
                .countByLivro_IdAndStatus(
                        idLivro,
                        StatusExemplar.DISPONIVEL
                );

        long reservasAtivas = reservaRepository
                .countByLivro_IdAndStatusAndDataReservaAfter(
                        idLivro,
                        StatusReserva.ATIVA,
                        limiteExpiracao
                );

        if (exemplaresDisponiveis <= reservasAtivas) {

            throw new RequestValidationException(
                    "disponibilidade",
                    "Os exemplares disponíveis estão comprometidos por reservas."
            );
        }
    }

    private void validarReserva(
            Reserva reserva,
            LocalDateTime agora
    ) {

        if (!reserva.estaAtiva()) {

            throw new RequestValidationException(
                    "reserva",
                    "A reserva informada não está ativa."
            );
        }

        LocalDateTime limiteExpiracao =
                agora.minusHours(prazoReservaHoras);

        if (!reserva.getDataReserva().isAfter(limiteExpiracao)) {

            throw new RequestValidationException(
                    "reserva",
                    "O prazo da reserva já expirou."
            );
        }

        if (reserva.getEmprestimo() != null) {

            throw new ResourceAlreadyExistsException(
                    "reserva",
                    "A reserva já possui um empréstimo associado."
            );
        }
    }

    private void validarExemplarDaReserva(
            Exemplar exemplar,
            Reserva reserva
    ) {

        if (!Objects.equals(
                exemplar.getLivro().getId(),
                reserva.getLivro().getId()
        )) {

            throw new RequestValidationException(
                    "exemplar",
                    "O exemplar não pertence ao livro da reserva."
            );
        }
    }

    private void validarRenovacao(
            Emprestimo emprestimo,
            long diasAdicionais,
            LocalDateTime agora
    ) {

        if (emprestimo.getStatus()
                != StatusEmprestimo.EM_ANDAMENTO) {

            throw new RequestValidationException(
                    "status",
                    "Somente empréstimos em andamento podem ser renovados."
            );
        }

        if (emprestimo.getDataPrevisaoDevolucao() == null) {

            throw new RequestValidationException(
                    "dataPrevisaoDevolucao",
                    "O empréstimo não possui previsão de devolução."
            );
        }

        if (agora.isAfter(
                emprestimo.getDataPrevisaoDevolucao()
        )) {

            throw new RequestValidationException(
                    "emprestimo",
                    "Empréstimos atrasados não podem ser renovados."
            );
        }

        if (diasAdicionais < 1
                || diasAdicionais > PRAZO_MAXIMO_DIAS) {

            throw new RequestValidationException(
                    "diasAdicionais",
                    "A renovação deve acrescentar entre 1 e 30 dias."
            );
        }

        if (emprestimo.getQuantidadeRenovacoes()
                >= limiteRenovacoes) {

            throw new RequestValidationException(
                    "renovacao",
                    "O limite de renovações foi atingido."
            );
        }

        LocalDateTime novaPrevisao =
                emprestimo.getDataPrevisaoDevolucao()
                        .plusDays(diasAdicionais);

        LocalDateTime prazoMaximo =
                emprestimo.getDataEmprestimo()
                        .plusDays(prazoTotalMaximoDias);

        if (novaPrevisao.isAfter(prazoMaximo)) {

            throw new RequestValidationException(
                    "renovacao",
                    "A renovação ultrapassa o prazo total permitido."
            );
        }
    }

    private void validarReservasDeOutrosUsuarios(
            Emprestimo emprestimo,
            LocalDateTime agora
    ) {

        Long idLivro = emprestimo.getExemplar()
                .getLivro()
                .getId();

        Long idUsuario = emprestimo.getUsuario()
                .getIdUsuario();

        boolean existeReserva = reservaRepository
                .existsByLivro_IdAndStatusAndUsuario_IdUsuarioNotAndDataReservaAfter(
                        idLivro,
                        StatusReserva.ATIVA,
                        idUsuario,
                        agora.minusHours(prazoReservaHoras)
                );

        if (existeReserva) {

            throw new RequestValidationException(
                    "renovacao",
                    "Outro usuário possui uma reserva ativa para este livro."
            );
        }
    }

    // ==================================================
    // SEGURANÇA E CONTROLE DE ACESSO
    // ==================================================

    private Long obterIdUsuarioParaConsulta() {

        Usuario autenticado = obterUsuarioAutenticado();

        if (possuiPerfilAdministrativo(autenticado)) {
            return null;
        }

        if (autenticado.getTipoUsuario() == TipoUsuario.LEITOR) {

            Long idUsuario = autenticado.getIdUsuario();

            if (idUsuario != null) {
                return idUsuario;
            }
        }

        throw new AccessDeniedException(
                "Você não possui permissão para consultar empréstimos."
        );
    }

    private boolean possuiPerfilAdministrativo(
            Usuario usuario
    ) {

        return usuario.getTipoUsuario() == TipoUsuario.ADMIN
                || usuario.getTipoUsuario() == TipoUsuario.BIBLIOTECARIO;
    }

    private void validarPermissaoAdministrativa() {

        Usuario autenticado = obterUsuarioAutenticado();

        if (!possuiPerfilAdministrativo(autenticado)) {

            throw new AccessDeniedException(
                    "Operação restrita a administradores e bibliotecários."
            );
        }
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
                "Você não possui permissão para acessar este empréstimo."
        );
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
    // BUSCA DE ENTIDADES
    // ==================================================

    private Emprestimo obterEmprestimo(Long id) {

        return emprestimoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id emprestimo",
                        String.format(
                                "Empréstimo de id %d inexistente.",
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

    private Exemplar obterExemplar(Long id) {

        return exemplarRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "id exemplar",
                        String.format(
                                "Exemplar de id %d inexistente.",
                                id
                        )
                ));
    }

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
}
