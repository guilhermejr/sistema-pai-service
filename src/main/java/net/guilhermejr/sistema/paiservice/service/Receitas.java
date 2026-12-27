package net.guilhermejr.sistema.paiservice.service;

import net.guilhermejr.sistema.paiservice.domain.entity.Medicamento;
import net.guilhermejr.sistema.paiservice.domain.entity.Receita;
import net.guilhermejr.sistema.paiservice.domain.enums.AlertaReceita;
import net.guilhermejr.sistema.paiservice.domain.enums.Situacao;
import net.guilhermejr.sistema.paiservice.domain.enums.SituacaoReceita;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;

/** As receitas dos controlados: uma por compra, sem validade. */
final class Receitas {

    /**
     * A falta de receita vira alerta (entra no "o que comprar") quando a data limite para comprar
     * está a até tantos dias: tempo de marcar consulta. Antes disso, o card só mostra que não há.
     */
    static final int JANELA_ALERTA_DIAS = 30;

    private Receitas() {
    }

    static SituacaoReceita situacao(Receita receita) {
        return receita.getCompra() != null ? SituacaoReceita.USADA : SituacaoReceita.DISPONIVEL;
    }

    /** A receita a usar na próxima compra: entre as disponíveis, a mais antiga. */
    static Optional<Receita> proxima(Medicamento medicamento) {
        return medicamento.getReceitas().stream()
                .filter(r -> situacao(r) == SituacaoReceita.DISPONIVEL)
                .min(Comparator.comparing(Receita::getEmissao).thenComparing(Receita::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())));
    }

    static long disponiveis(Medicamento medicamento) {
        return medicamento.getReceitas().stream().filter(r -> situacao(r) == SituacaoReceita.DISPONIVEL).count();
    }

    static AlertaReceita alerta(Medicamento medicamento, Estoque.Resultado estoque, LocalDate hoje) {
        if (!medicamento.isControlado() || estoque.situacao() == Situacao.SUSPENSO) return null;
        if (estoque.comprarAte().isAfter(hoje.plusDays(JANELA_ALERTA_DIAS))) return null;
        return proxima(medicamento).isEmpty() ? AlertaReceita.SEM_RECEITA : null;
    }

}
