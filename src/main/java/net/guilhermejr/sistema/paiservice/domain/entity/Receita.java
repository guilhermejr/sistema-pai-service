package net.guilhermejr.sistema.paiservice.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/** Receita de um medicamento controlado. Vale uma compra (a farmácia retém) e não tem validade. */
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@NoArgsConstructor
@Entity
@Table(name = "receitas")
public class Receita extends Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false, updatable = false)
    private Medicamento medicamento;

    @Column(nullable = false)
    private LocalDate emissao;

    private String medico;

    private String observacao;

    /** A compra que usou esta receita; null enquanto estiver disponível. */
    @OneToOne(mappedBy = "receita", fetch = FetchType.LAZY)
    private Compra compra;

}
