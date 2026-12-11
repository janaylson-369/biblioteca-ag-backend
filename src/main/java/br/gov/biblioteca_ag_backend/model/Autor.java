package br.gov.biblioteca_ag_backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "autor")
public class Autor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_autor")
    private Long id;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "livro_autor",
            joinColumns = @JoinColumn(name = "id_autor"),
            inverseJoinColumns = @JoinColumn(name = "id_livro"),
            uniqueConstraints = @UniqueConstraint(
                    columnNames = {"id_autor", "id_livro"}
            )
    )
    private Set<Livro> livros = new HashSet<>();

    @Column(nullable = false)
    @NotBlank(message = "campo não pode ser vazio.")
    private String nome;

    public Autor(String nome) {
        this.nome = nome;
    }

    public void vincularLivro(Livro livro) {
        getLivros().add(livro);
    }
}
