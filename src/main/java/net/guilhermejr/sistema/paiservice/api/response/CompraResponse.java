package net.guilhermejr.sistema.paiservice.api.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class CompraResponse {

    private Long id;
    private LocalDate data;
    private Integer embalagens;
    private BigDecimal quantidade;
    private BigDecimal valor;
    private Long receitaId;
    private LocalDate receitaEmissao;
    private String observacao;
    /** false quando a compra já estava no armário na última conferência (entrou na contagem). */
    private boolean contaNoEstoque;

}
