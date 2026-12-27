package net.guilhermejr.sistema.paiservice.domain.enums;

/** As receitas não têm validade: valem até serem usadas numa compra. */
public enum SituacaoReceita {
    /** Ainda não foi usada. */
    DISPONIVEL,
    /** Retida numa compra. */
    USADA
}
