package net.guilhermejr.sistema.paiservice.service;

import net.guilhermejr.sistema.paiservice.domain.entity.Compra;
import net.guilhermejr.sistema.paiservice.domain.entity.Medicamento;
import net.guilhermejr.sistema.paiservice.domain.enums.Situacao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/**
 * O estoque de hoje e quando comprar. Parte do ponto gravado no medicamento ("em estoqueData
 * havia estoqueQuantidade"), desconta o consumo diário da posologia e soma as compras feitas
 * depois dele, nunca deixando o estoque abaixo de zero no meio do caminho (se acabou antes de
 * uma compra, a compra recomeça do zero).
 */
final class Estoque {

    /** A data limite para comprar a até tantos dias de hoje deixa o medicamento "em breve". */
    static final int DIAS_EM_BREVE = 7;

    private Estoque() {
    }

    record Resultado(BigDecimal atual, BigDecimal consumoDiario, Integer diasRestantes,
                     LocalDate acabaEm, LocalDate comprarAte, Situacao situacao) {
    }

    /** dose × vezes ÷ intervalo: 1 comprimido 2× ao dia = 2; 1 comprimido 1× a cada 7 dias ≈ 0,1429. */
    static BigDecimal consumoDiario(Medicamento medicamento) {
        return medicamento.getDose()
                .multiply(BigDecimal.valueOf(medicamento.getVezes()))
                .divide(BigDecimal.valueOf(medicamento.getIntervaloDias()), 6, RoundingMode.HALF_UP);
    }

    /**
     * Se a compra soma ao ponto de partida ou já está dentro dele. Depois da data do ponto, sempre
     * soma. No mesmo dia, só se foi lançada depois de o ponto ser gravado (a contagem foi feita
     * antes de chegar a compra). Antes da data, uma contagem feita à mão já incluía o que estava
     * no armário; um ponto automático (gravado pelo serviço ao mudar a posologia) foi calculado só
     * com as compras lançadas até então, e as lançadas depois somam.
     */
    static boolean compraConta(Medicamento medicamento, Compra compra) {
        if (compra.getData().isAfter(medicamento.getEstoqueData())) return true;
        boolean lancadaDepois = compra.getCriado() == null || compra.getCriado().isAfter(medicamento.getEstoqueEm());
        if (!lancadaDepois) return false;
        return compra.getData().isEqual(medicamento.getEstoqueData()) || medicamento.isEstoqueAutomatico();
    }

    /** O que se toma em {@code dias} dias, sem arredondar o consumo diário antes (1/7 não é exato). */
    private static BigDecimal consumoEm(Medicamento medicamento, long dias) {
        if (!medicamento.isAtivo() || dias <= 0) return BigDecimal.ZERO;
        return medicamento.getDose()
                .multiply(BigDecimal.valueOf(medicamento.getVezes()))
                .multiply(BigDecimal.valueOf(dias))
                .divide(BigDecimal.valueOf(medicamento.getIntervaloDias()), 6, RoundingMode.HALF_UP);
    }

    /** Quanto havia no fim do dia {@code dia} (que não pode ser antes do ponto de partida). */
    static BigDecimal quantidadeEm(Medicamento medicamento, LocalDate dia) {
        LocalDate inicio = medicamento.getEstoqueData();
        List<Compra> compras = medicamento.getCompras().stream()
                .filter(c -> compraConta(medicamento, c))
                .filter(c -> !c.getData().isAfter(dia))
                .sorted(Comparator.comparing(Compra::getData))
                .toList();

        BigDecimal quantidade = medicamento.getEstoqueQuantidade();
        LocalDate cursor = inicio;
        for (Compra compra : compras) {
            LocalDate data = compra.getData().isBefore(inicio) ? inicio : compra.getData();
            quantidade = consumir(medicamento, quantidade, cursor, data).add(compra.getQuantidade());
            cursor = data;
        }
        return consumir(medicamento, quantidade, cursor, dia).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal consumir(Medicamento medicamento, BigDecimal quantidade, LocalDate de, LocalDate ate) {
        BigDecimal resto = quantidade.subtract(consumoEm(medicamento, ChronoUnit.DAYS.between(de, ate)));
        return resto.signum() < 0 ? BigDecimal.ZERO : resto;
    }

    static Resultado calcular(Medicamento medicamento, LocalDate hoje) {
        LocalDate dia = hoje.isBefore(medicamento.getEstoqueData()) ? medicamento.getEstoqueData() : hoje;
        BigDecimal atual = quantidadeEm(medicamento, dia);
        if (!medicamento.isAtivo()) {
            return new Resultado(atual, BigDecimal.ZERO, null, null, null, Situacao.SUSPENSO);
        }

        BigDecimal consumo = consumoDiario(medicamento);
        // atual × intervalo ÷ (dose × vezes), sem passar pelo consumo diário arredondado.
        int dias = atual.multiply(BigDecimal.valueOf(medicamento.getIntervaloDias()))
                .divide(medicamento.getDose().multiply(BigDecimal.valueOf(medicamento.getVezes())), 0, RoundingMode.FLOOR)
                .intValue();
        LocalDate acabaEm = hoje.plusDays(dias);
        LocalDate comprarAte = acabaEm.minusDays(medicamento.getFolgaDias());

        Situacao situacao;
        if (atual.compareTo(medicamento.getDose()) < 0) situacao = Situacao.ACABOU;
        else if (!comprarAte.isAfter(hoje)) situacao = Situacao.COMPRAR;
        else if (!comprarAte.isAfter(hoje.plusDays(DIAS_EM_BREVE))) situacao = Situacao.EM_BREVE;
        else situacao = Situacao.OK;

        return new Resultado(atual, consumo.setScale(4, RoundingMode.HALF_UP), dias, acabaEm, comprarAte, situacao);
    }

}
