package br.gov.biblioteca_ag_backend.model;

import br.gov.biblioteca_ag_backend.enums.StatusExemplar;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "exemplar")
public class Exemplar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_exemplar")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_livro", nullable = false)
    @NotNull
    private Livro livro;

    @OneToMany(mappedBy = "exemplar", fetch = FetchType.LAZY)
    private List<Emprestimo> emprestimos = new ArrayList<>();

    private String localizacaoEstante;

    @NotNull(message = "O status do exemplar é obrigatório.")
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatusExemplar status = StatusExemplar.DISPONIVEL;

    @NotBlank(message = "O número de tombamento é obrigatório.")
    @Column(name = "n_tombamento", nullable = false, unique = true)
    private String nTombamento;

    public Exemplar(
            Livro livro,
            String localizacaoEstante,
            String nTombamento
    ) {
        this.livro = livro;
        this.localizacaoEstante = localizacaoEstante;
        this.nTombamento = nTombamento;
    }

    public void atualizarStatus(StatusExemplar novoStatus) {
        setStatus(novoStatus);
    }

    public boolean estaDisponivel() {
        return status == StatusExemplar.DISPONIVEL;
    }
}