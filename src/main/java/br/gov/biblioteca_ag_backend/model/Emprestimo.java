package br.gov.biblioteca_ag_backend.model;

import br.gov.biblioteca_ag_backend.enums.StatusEmprestimo;
import br.gov.biblioteca_ag_backend.enums.StatusExemplar;

import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;
import br.gov.biblioteca_ag_backend.exceptions.ResourceAlreadyExistsException;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "emprestimo")
public class Emprestimo {

    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Fortaleza");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_emprestimo")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    @NotNull
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_exemplar", nullable = false)
    @NotNull
    private Exemplar exemplar;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_reserva", unique = true)
    private Reserva reserva;

    private LocalDateTime dataEmprestimo =
            LocalDateTime.now(FUSO_HORARIO);

    private LocalDateTime dataPrevisaoDevolucao;

    private LocalDateTime dataDevolucaoReal;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatusEmprestimo status =
            StatusEmprestimo.EM_ANDAMENTO;

    @Column(name = "quantidade_renovacoes", nullable = false)
    private int quantidadeRenovacoes = 0;

    public Emprestimo(
            Usuario usuario,
            Exemplar exemplar,
            LocalDateTime dataPrevisaoDevolucao
    ) {
        this.usuario = usuario;
        this.exemplar = exemplar;
        this.dataPrevisaoDevolucao = dataPrevisaoDevolucao;
    }

    public void registrarDevolucao() {

        if (status == StatusEmprestimo.CONCLUIDO) {

            throw new ResourceAlreadyExistsException(
                    "emprestimo",
                    String.format(
                            "O empréstimo de id %d já foi concluído.",
                            id
                    )
            );
        }

        if (!estaAberto()) {

            throw new RequestValidationException(
                    "status",
                    "O empréstimo não está aberto."
            );
        }

        this.dataDevolucaoReal =
                LocalDateTime.now(FUSO_HORARIO);

        this.status = StatusEmprestimo.CONCLUIDO;

        exemplar.atualizarStatus(
                StatusExemplar.DISPONIVEL
        );
    }

    public void renovar(long diasAdicionais) {

        if (status != StatusEmprestimo.EM_ANDAMENTO) {

            throw new RequestValidationException(
                    "status",
                    "Somente empréstimos em andamento podem ser renovados."
            );
        }

        if (dataPrevisaoDevolucao == null) {

            throw new RequestValidationException(
                    "dataPrevisaoDevolucao",
                    "O empréstimo não possui previsão de devolução."
            );
        }

        if (verificarAtraso()) {

            throw new RequestValidationException(
                    "emprestimo",
                    "Empréstimos atrasados não podem ser renovados."
            );
        }

        if (diasAdicionais <= 0) {

            throw new RequestValidationException(
                    "diasAdicionais",
                    "Os dias adicionais devem ser positivos."
            );
        }

        this.dataPrevisaoDevolucao =
                this.dataPrevisaoDevolucao.plusDays(
                        diasAdicionais
                );
    }

    public boolean verificarAtraso() {

        if (!estaAberto()) {
            return false;
        }

        if (status == StatusEmprestimo.ATRASADO) {
            return true;
        }

        return dataPrevisaoDevolucao != null
                && LocalDateTime.now(FUSO_HORARIO)
                .isAfter(dataPrevisaoDevolucao);
    }

    public boolean estaAberto() {

        return status == StatusEmprestimo.EM_ANDAMENTO
                || status == StatusEmprestimo.ATRASADO;
    }

    public void marcarAtrasado() {

        if (status == StatusEmprestimo.EM_ANDAMENTO
                && verificarAtraso()) {

            this.status = StatusEmprestimo.ATRASADO;
        }
    }

    public StatusEmprestimo getStatusEfetivo() {

        if (verificarAtraso()) {
            return StatusEmprestimo.ATRASADO;
        }

        return this.status;
    }
}