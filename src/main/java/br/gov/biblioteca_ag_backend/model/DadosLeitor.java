package br.gov.biblioteca_ag_backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "dados_leitor")
public class DadosLeitor {

    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Fortaleza");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_dado_leitor")
    private Long id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(
            name = "id_usuario",
            unique = true,
            nullable = false
    )
    private Usuario usuario;

    @NotNull
    @Past
    private LocalDate dataNascimento;

    @Column(nullable = false)
    private Boolean bloqueio = false;

    @Column(name = "motivo_bloqueio")
    private String motivoBloqueio;

    @Column(name = "bloqueio_ate")
    private LocalDate bloqueioAte;

    @Size(max = 255)
    private String logradouro;

    @Size(max = 255)
    private String numero;

    @Size(max = 255)
    private String complemento;

    @Size(max = 255)
    private String bairro;

    @Size(max = 100)
    @Column(length = 100)
    private String nomeResponsavel;

    @Size(max = 100)
    @Column(length = 100)
    private String contatoResponsavel;

    @Column(name = "consentimento_responsavel_em")
    private LocalDateTime consentimentoResponsavelEm;

    public DadosLeitor(
            Usuario usuario,
            LocalDate dataNascimento,
            String logradouro,
            String numero,
            String complemento,
            String bairro
    ) {
        this.usuario = usuario;
        this.dataNascimento = dataNascimento;
        this.logradouro = logradouro;
        this.numero = numero;
        this.complemento = complemento;
        this.bairro = bairro;
    }

    public void aplicarBloqueio(String motivo, LocalDate ate) {

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(
                    "O motivo do bloqueio é obrigatório."
            );
        }

        if (ate == null
                || ate.isBefore(LocalDate.now(FUSO_HORARIO))) {

            throw new IllegalArgumentException(
                    "A data final do bloqueio deve ser hoje ou uma data futura."
            );
        }

        this.bloqueio = true;
        this.motivoBloqueio = motivo;
        this.bloqueioAte = ate;
    }

    public void removerBloqueio() {

        this.bloqueio = false;
        this.motivoBloqueio = null;
        this.bloqueioAte = null;
    }

    public boolean estaBloqueado() {

        if (this.bloqueioAte == null) {
            return false;
        }

        return !LocalDate.now(FUSO_HORARIO)
                .isAfter(this.bloqueioAte);
    }

    public Boolean getBloqueio() {
        return estaBloqueado();
    }

    public boolean isMenorDeDozeAnos() {

        if (this.dataNascimento == null) {
            return false;
        }

        int idade = Period.between(
                this.dataNascimento,
                LocalDate.now(FUSO_HORARIO)
        ).getYears();

        return idade < 12;
    }
}