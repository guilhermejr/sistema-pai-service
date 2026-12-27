package net.guilhermejr.sistema.paiservice.service;

import net.guilhermejr.sistema.paiservice.domain.entity.Compra;
import net.guilhermejr.sistema.paiservice.domain.entity.Medicamento;
import net.guilhermejr.sistema.paiservice.domain.entity.Receita;
import net.guilhermejr.sistema.paiservice.domain.enums.AlertaReceita;
import net.guilhermejr.sistema.paiservice.domain.enums.SituacaoReceita;
import net.guilhermejr.sistema.paiservice.exception.ExceptionDefault;
import net.guilhermejr.sistema.paiservice.api.request.CompraRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static net.guilhermejr.sistema.paiservice.service.EstoqueTest.HOJE;
import static net.guilhermejr.sistema.paiservice.service.EstoqueTest.medicamento;
import static org.junit.jupiter.api.Assertions.*;

class ReceitasTest {

    static Receita receita(Medicamento m, long id, String emissao) {
        Receita r = new Receita();
        r.setId(id);
        r.setMedicamento(m);
        r.setEmissao(LocalDate.parse(emissao));
        m.getReceitas().add(r);
        return r;
    }

    static Medicamento controlado(String quantidade) {
        Medicamento m = medicamento(quantidade, HOJE.toString());
        m.setControlado(true);
        return m;
    }

    @Test
    void semValidadeSoDisponivelOuUsada() {

        Medicamento m = controlado("20");
        // Emitida há um ano: continua disponível.
        Receita antiga = receita(m, 1, "2025-12-01");
        Receita usada = receita(m, 2, "2026-12-01");
        Compra compra = new Compra();
        compra.setData(LocalDate.of(2026, 12, 5));
        usada.setCompra(compra);

        assertEquals(SituacaoReceita.DISPONIVEL, Receitas.situacao(antiga));
        assertEquals(SituacaoReceita.USADA, Receitas.situacao(usada));
        assertEquals(1, Receitas.disponiveis(m));

    }

    @Test
    void proximaEhAMaisAntiga() {

        Medicamento m = controlado("20");
        receita(m, 1, "2026-12-20");
        receita(m, 2, "2026-12-10");
        assertEquals(2L, Receitas.proxima(m).orElseThrow().getId());

    }

    @Test
    void alertaSoPertoDaCompra() {

        // 20 comprimidos: compra até 30/12. Sem receita: alerta; com uma disponível, não.
        Medicamento m = controlado("20");
        assertEquals(AlertaReceita.SEM_RECEITA, Receitas.alerta(m, Estoque.calcular(m, HOJE), HOJE));
        receita(m, 1, "2026-06-01");
        assertNull(Receitas.alerta(m, Estoque.calcular(m, HOJE), HOJE));

        // 200 comprimidos: a compra é daqui a mais de 30 dias, ainda sem alerta.
        Medicamento longe = controlado("200");
        assertNull(Receitas.alerta(longe, Estoque.calcular(longe, HOJE), HOJE));

        // Não controlado nunca alerta.
        Medicamento livre = medicamento("2", HOJE.toString());
        assertNull(Receitas.alerta(livre, Estoque.calcular(livre, HOJE), HOJE));

    }

    @Test
    void compraDeControladoPrecisaDeReceitaDisponivel() {

        Medicamento m = controlado("20");
        receita(m, 1, "2026-12-20");
        CompraRequest semReceita = CompraRequest.builder().data(HOJE).quantidade(BigDecimal.TEN).build();
        assertThrows(ExceptionDefault.class, () -> PaiService.receitaDaCompra(m, semReceita));

        CompraRequest antesDaEmissao = CompraRequest.builder().data(LocalDate.of(2026, 12, 19)).quantidade(BigDecimal.TEN).receitaId(1L).build();
        assertThrows(ExceptionDefault.class, () -> PaiService.receitaDaCompra(m, antesDaEmissao));

        // Meses depois da emissão ainda vale.
        CompraRequest depois = CompraRequest.builder().data(LocalDate.of(2027, 6, 1)).quantidade(BigDecimal.TEN).receitaId(1L).build();
        assertEquals(1L, PaiService.receitaDaCompra(m, depois).getId());

        CompraRequest outra = CompraRequest.builder().data(HOJE).quantidade(BigDecimal.TEN).receitaId(9L).build();
        assertThrows(ExceptionDefault.class, () -> PaiService.receitaDaCompra(m, outra));

    }

    @Test
    void receitaUsadaNaoServeDeNovo() {

        Medicamento m = controlado("20");
        Receita r = receita(m, 1, "2026-12-20");
        Compra compra = new Compra();
        compra.setData(LocalDate.of(2026, 12, 21));
        r.setCompra(compra);
        CompraRequest request = CompraRequest.builder().data(HOJE).quantidade(BigDecimal.TEN).receitaId(1L).build();
        ExceptionDefault erro = assertThrows(ExceptionDefault.class, () -> PaiService.receitaDaCompra(m, request));
        assertTrue(erro.getMessage().contains("21/12/2026"));

    }

    @Test
    void naoControladoNaoUsaReceita() {

        Medicamento m = medicamento("20", HOJE.toString());
        assertNull(PaiService.receitaDaCompra(m, CompraRequest.builder().data(HOJE).quantidade(BigDecimal.TEN).build()));
        assertThrows(ExceptionDefault.class, () -> PaiService.receitaDaCompra(m,
                CompraRequest.builder().data(HOJE).quantidade(BigDecimal.TEN).receitaId(1L).build()));

    }

}
