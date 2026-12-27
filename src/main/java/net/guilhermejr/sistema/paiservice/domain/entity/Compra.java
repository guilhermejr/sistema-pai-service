package net.guilhermejr.sistema.paiservice.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Uma compra: as unidades entram no estoque na data dela. */
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@NoArgsConstructor
@Entity
@Table(name = "compras")
public class Compra extends Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false, updatable = false)
    private Medicamento medicamento;

    @Column(nullable = false)
    private LocalDate data;

    private Integer embalagens;

    @Column(nullable = false)
    private BigDecimal quantidade;

    private BigDecimal valor;

    /** A receita retida pela farmácia (só nos controlados). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receita_id")
    private Receita receita;

    private String observacao;

}
