package br.gov.biblioteca_ag_backend.model;

import br.gov.biblioteca_ag_backend.enums.StatusReserva;
import br.gov.biblioteca_ag_backend.exceptions.RequestValidationException;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "reserva")
public class Reserva {

    private static final ZoneId FUSO_HORARIO =
            ZoneId.of("America/Fortaleza");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_livro", nullable = false)
    private Livro livro;

    @OneToOne(mappedBy = "reserva", fetch = FetchType.EAGER)
    private Emprestimo emprestimo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private LocalDateTime dataReserva =
            LocalDateTime.now(FUSO_HORARIO);

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatusReserva status = StatusReserva.ATIVA;

    public Reserva(Livro livro, Usuario usuario) {
        this.livro = livro;
        this.usuario = usuario;
    }

    public void cancelar() {

        validarReservaAtiva();

        this.status = StatusReserva.CANCELADA;
    }

    public void marcarAtendida() {

        validarReservaAtiva();

        this.status = StatusReserva.ATENDIDA;
    }

    public void expirar() {

        validarReservaAtiva();

        this.status = StatusReserva.EXPIRADA;
    }

    public boolean verificarExpiracao() {

        return this.status == StatusReserva.EXPIRADA;
    }

    public boolean estaAtiva() {

        return this.status == StatusReserva.ATIVA;
    }

    private void validarReservaAtiva() {

        if (!estaAtiva()) {

            throw new RequestValidationException(
                    "status",
                    "A operação exige uma reserva ativa."
            );
        }
    }
}