package dev.ramondp.p1_spring_security.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(name = "documentos")
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private User usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(name = "nome_arquivo_original", length = 255)
    private String nomeArquivoOriginal;

    @Column(name = "tipo_entrada", nullable = false, length = 30)
    private String tipoEntrada;

    @Column(name = "conteudo_extraido", nullable = false, columnDefinition = "TEXT")
    private String conteudoExtraido;

    @Column(columnDefinition = "TEXT")
    private String resumo;

    @Column(name = "categoria_sugerida", length = 100)
    private String categoriaSugerida;

    @Column(length = 500)
    private String tags;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_analise", nullable = false, length = 30)
    private StatusAnalise statusAnalise;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @PrePersist
    void prePersist() {
        LocalDateTime agora = LocalDateTime.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    @PreUpdate
    void preUpdate() {
        this.atualizadoEm = LocalDateTime.now();
    }
}
