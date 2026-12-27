package net.guilhermejr.sistema.paiservice.api.response;

import lombok.Builder;
import lombok.Getter;
import net.guilhermejr.sistema.paiservice.domain.enums.AlertaReceita;
import net.guilhermejr.sistema.paiservice.domain.enums.Situacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class MedicamentoResponse {

    private Long id;
    private String nome;
    private String concentracao;
    private String unidade;
    private BigDecimal unidadesPorEmbalagem;
    private BigDecimal dose;
    private Integer vezes;
    private Integer intervaloDias;
    private String horarios;
    private String instrucoes;
    private boolean controlado;
    private Integer folgaDias;
    private boolean ativo;
    private String observacao;

    /** O ponto de partida gravado (última conferência ou ajuste automático). */
    private BigDecimal estoqueQuantidade;
    private LocalDate estoqueData;
    private boolean estoqueAutomatico;

    /** Calculados para hoje. */
    private BigDecimal estoqueAtual;
    private BigDecimal embalagensAtuais;
    private BigDecimal consumoDiario;
    /** null quando suspenso. */
    private Integer diasRestantes;
    private LocalDate acabaEm;
    private LocalDate comprarAte;
    private Situacao situacao;

    /** Só nos controlados: a receita a usar na próxima compra e quantas estão disponíveis. */
    private ReceitaResponse proximaReceita;
    private long receitasDisponiveis;
    private AlertaReceita alertaReceita;

    private LocalDate ultimaCompra;
    /** Mais recentes primeiro. */
    private List<CompraResponse> compras;
    private List<ReceitaResponse> receitas;

}
