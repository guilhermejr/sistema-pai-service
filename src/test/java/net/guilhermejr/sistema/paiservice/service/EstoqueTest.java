package net.guilhermejr.sistema.paiservice.service;

import net.guilhermejr.sistema.paiservice.domain.entity.Compra;
import net.guilhermejr.sistema.paiservice.domain.entity.Medicamento;
import net.guilhermejr.sistema.paiservice.domain.enums.Situacao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EstoqueTest {

    static final LocalDate HOJE = LocalDate.of(2026, 12, 27);

    /** 1 comprimido 2× ao dia, caixa de 30, folga de 7 dias, contado em {@code data} às 10h. */
    static Medicamento medicamento(String quantidade, String data) {
        Medicamento m = new Medicamento();
        m.setId(1L);
        m.setNome("Losartana");
        m.setUnidade("comprimido");
        m.setUnidadesPorEmbalagem(new BigDecimal("30"));
        m.setDose(BigDecimal.ONE);
        m.setVezes(2);
        m.setIntervaloDias(1);
        m.setFolgaDias(7);
        m.setEstoqueQuantidade(new BigDecimal(quantidade));
        m.setEstoqueData(LocalDate.parse(data));
        m.setEstoqueEm(LocalDate.parse(data).atTime(10, 0));
        return m;
    }

    static Compra compra(Medicamento m, long id, String data, String quantidade, LocalDateTime lancada) {
        Compra c = new Compra();
        c.setId(id);
        c.setMedicamento(m);
        c.setData(LocalDate.parse(data));
        c.setQuantidade(new BigDecimal(quantidade));
        c.setCriado(lancada);
        m.getCompras().add(c);
        return c;
    }

    @Test
    void descontaOConsumoDesdeAContagem() {

        // 60 em 20/12, 2 por dia: 7 dias depois restam 46, que duram 23 dias.
        Estoque.Resultado r = Estoque.calcular(medicamento("60", "2026-12-20"), HOJE);
        assertEquals(new BigDecimal("46.00"), r.atual());
        assertEquals(23, r.diasRestantes());
        assertEquals(LocalDate.of(2027, 1, 19), r.acabaEm());
        assertEquals(LocalDate.of(2027, 1, 12), r.comprarAte());
        assertEquals(Situacao.OK, r.situacao());

    }

    @Test
    void situacaoPelaDataLimite() {

        // 20 comprimidos = 10 dias; comprar até 3 dias antes de acabar... folga 7: em 3 dias.
        assertEquals(Situacao.EM_BREVE, Estoque.calcular(medicamento("20", "2026-12-27"), HOJE).situacao());
        // 14 = 7 dias: a data limite é hoje.
        assertEquals(Situacao.COMPRAR, Estoque.calcular(medicamento("14", "2026-12-27"), HOJE).situacao());
        // Menos que uma dose.
        assertEquals(Situacao.ACABOU, Estoque.calcular(medicamento("0.5", "2026-12-27"), HOJE).situacao());
        // 32 = 16 dias, limite em 9 dias: fora da semana.
        assertEquals(Situacao.OK, Estoque.calcular(medicamento("32", "2026-12-27"), HOJE).situacao());

    }

    @Test
    void naoFicaNegativoEACompraRecomecaDoZero() {

        // 10 em 01/12 acabam em 06/12; a compra de 30 em 20/12 não paga o que faltou.
        Medicamento m = medicamento("10", "2026-12-01");
        compra(m, 1, "2026-12-20", "30", LocalDateTime.of(2026, 12, 20, 15, 0));
        // 30 em 20/12 menos 7 dias × 2 = 16.
        assertEquals(new BigDecimal("16.00"), Estoque.calcular(m, HOJE).atual());

    }

    @Test
    void compraAntesDaContagemJaEstaNela() {

        Medicamento m = medicamento("40", "2026-12-20");
        Compra antes = compra(m, 1, "2026-12-18", "30", LocalDateTime.of(2026, 12, 18, 9, 0));
        // Lançada depois da contagem, mas com data anterior: já estava no armário.
        Compra esquecida = compra(m, 2, "2026-12-19", "30", LocalDateTime.of(2026, 12, 21, 9, 0));
        Compra mesmoDiaDepois = compra(m, 3, "2026-12-20", "30", LocalDateTime.of(2026, 12, 20, 18, 0));
        Compra mesmoDiaAntes = compra(m, 4, "2026-12-20", "30", LocalDateTime.of(2026, 12, 20, 8, 0));

        assertFalse(Estoque.compraConta(m, antes));
        assertFalse(Estoque.compraConta(m, esquecida));
        assertTrue(Estoque.compraConta(m, mesmoDiaDepois));
        assertFalse(Estoque.compraConta(m, mesmoDiaAntes));
        // 40 + 30 − 7 × 2.
        assertEquals(new BigDecimal("56.00"), Estoque.calcular(m, HOJE).atual());

    }

    @Test
    void pontoAutomaticoSomaCompraLancadaDepoisComDataAnterior() {

        Medicamento m = medicamento("40", "2026-12-20");
        m.setEstoqueAutomatico(true);
        compra(m, 1, "2026-12-19", "30", LocalDateTime.of(2026, 12, 21, 9, 0));
        // A compra entra no ponto (20/12): 70 − 14.
        assertEquals(new BigDecimal("56.00"), Estoque.calcular(m, HOJE).atual());

    }

    @Test
    void posologiaSemanalEDoseFracionada() {

        // Meio comprimido 1× a cada 7 dias: 4 comprimidos duram 56 dias.
        Medicamento m = medicamento("4", "2026-12-27");
        m.setDose(new BigDecimal("0.5"));
        m.setVezes(1);
        m.setIntervaloDias(7);
        Estoque.Resultado r = Estoque.calcular(m, HOJE);
        assertEquals(56, r.diasRestantes());
        assertEquals(new BigDecimal("0.0714"), r.consumoDiario());

    }

    @Test
    void suspensoNaoConsome() {

        Medicamento m = medicamento("20", "2026-12-01");
        m.setAtivo(false);
        Estoque.Resultado r = Estoque.calcular(m, HOJE);
        assertEquals(new BigDecimal("20.00"), r.atual());
        assertEquals(Situacao.SUSPENSO, r.situacao());
        assertNull(r.comprarAte());

    }

}
