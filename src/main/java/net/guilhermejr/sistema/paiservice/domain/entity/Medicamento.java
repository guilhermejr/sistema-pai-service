package net.guilhermejr.sistema.paiservice.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Um medicamento em uso (ou suspenso). O estoque não é gravado a cada dia: guarda-se um ponto de
 * partida ({@code estoqueQuantidade} em {@code estoqueData}) e o {@code Estoque} desconta o
 * consumo da posologia e soma as compras feitas depois dele.
 */
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@NoArgsConstructor
@Entity
@Table(name = "medicamentos")
public class Medicamento extends Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false)
    private String nome;

    private String concentracao;

    @Column(nullable = false)
    private String unidade;

    @Column(name = "unidades_por_embalagem", nullable = false)
    private BigDecimal unidadesPorEmbalagem;

    @Column(nullable = false)
    private BigDecimal dose;

    @Column(nullable = false)
    private Integer vezes;

    @Column(name = "intervalo_dias", nullable = false)
    private Integer intervaloDias;

    private String horarios;

    private String instrucoes;

    @Column(nullable = false)
    private boolean controlado;

    @Column(name = "folga_dias", nullable = false)
    private Integer folgaDias;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "estoque_quantidade", nullable = false)
    private BigDecimal estoqueQuantidade;

    @Column(name = "estoque_data", nullable = false)
    private LocalDate estoqueData;

    @Column(name = "estoque_em", nullable = false)
    private LocalDateTime estoqueEm;

    @Column(name = "estoque_automatico", nullable = false)
    private boolean estoqueAutomatico;

    private String observacao;

    /** Sem cascade: o banco apaga compras e receitas junto (on delete cascade). */
    @OneToMany(mappedBy = "medicamento")
    private Set<Compra> compras = new LinkedHashSet<>();

    @OneToMany(mappedBy = "medicamento")
    private Set<Receita> receitas = new LinkedHashSet<>();

    /** Nome com a concentração, como aparece nas mensagens: "Losartana 50 mg". */
    public String descricao() {
        return concentracao == null ? nome : nome + " " + concentracao;
    }

}
