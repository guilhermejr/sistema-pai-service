package net.guilhermejr.sistema.paiservice.api.response;

import lombok.Builder;
import lombok.Getter;
import net.guilhermejr.sistema.paiservice.domain.enums.SituacaoReceita;

import java.time.LocalDate;

@Getter
@Builder
public class ReceitaResponse {

    private Long id;
    private LocalDate emissao;
    private String medico;
    private String observacao;
    private SituacaoReceita situacao;
    /** A compra em que foi retida, quando usada. */
    private LocalDate compraData;

}
