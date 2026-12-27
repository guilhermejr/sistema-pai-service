package net.guilhermejr.sistema.paiservice.domain.enums;

/** Situação do estoque de um medicamento, da mais urgente para a mais tranquila. */
public enum Situacao {
    /** Não dá mais uma dose. */
    ACABOU,
    /** A data limite para comprar (o fim do estoque menos a folga) já chegou. */
    COMPRAR,
    /** A data limite chega nos próximos dias. */
    EM_BREVE,
    OK,
    /** Suspenso: não consome. */
    SUSPENSO
}
