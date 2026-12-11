package br.gov.biblioteca_ag_backend.model;

import br.gov.biblioteca_ag_backend.enums.StatusExemplar;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "livro")
public class Livro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_livro")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_categoria")
    private Categoria categoria;

    @ManyToMany(mappedBy = "livros", fetch = FetchType.LAZY)
    private Set<Autor> autores = new HashSet<>();

    @OneToMany(mappedBy = "livro", fetch = FetchType.LAZY)
    private List<Exemplar> exemplares = new ArrayList<>();

    @OneToMany(mappedBy = "livro", fetch = FetchType.LAZY)
    private List<Reserva> reservas = new ArrayList<>();

    @NotBlank(message = "O título não deve ficar em branco.")
    @Size(max = 255, message = "O título deve ter no máximo 255 caracteres.")
    @Column(nullable = false, length = 255)
    private String titulo;

    @Column(unique = true, length = 20)
    @Size(max = 20, message = "O ISBN deve ter no máximo 20 caracteres.")
    private String isbn;

    @Size(max = 255, message = "A editora deve ter no máximo 255 caracteres.")
    @Column(length = 255)
    private String editora;

    @Column(columnDefinition = "TEXT")
    private String capa;

    @Column(columnDefinition = "TEXT")
    private String sinopse;

    @Column
    private Integer anoPublicacao;

    public Livro(
            Categoria categoria,
            String titulo,
            String isbn,
            String editora,
            String capa,
            String sinopse,
            Integer anoPublicacao
    ) {
        this.categoria = categoria;
        this.titulo = titulo;
        this.isbn = isbn;
        this.editora = editora;
        this.capa = capa;
        this.sinopse = sinopse;
        this.anoPublicacao = anoPublicacao;
    }

    public void adicionarAutor(Autor autor) {
        autores.add(autor);
        autor.getLivros().add(this);
    }

    public void removerAutor(Autor autor) {
        autores.remove(autor);
        autor.getLivros().remove(this);
    }

    public int obterExemplaresDisponiveis() {

        int quantidade = 0;

        for (Exemplar exemplar : exemplares) {

            if (exemplar.getStatus() == StatusExemplar.DISPONIVEL) {
                quantidade++;
            }
        }

        return quantidade;
    }
}