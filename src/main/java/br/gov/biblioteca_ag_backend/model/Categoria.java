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
@Table(name = "categoria")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Long id;

    @OneToMany(mappedBy = "categoria", fetch = FetchType.LAZY)
    private Set<Livro> livros = new HashSet<>();

    @NotBlank(message = "campo não pode ser vazio.")
    private String nome;

    public Categoria(String nome) {
        this.nome = nome;
    }

    public void adicionarLivro(Livro livro) {
        getLivros().add(livro);
    }

}
