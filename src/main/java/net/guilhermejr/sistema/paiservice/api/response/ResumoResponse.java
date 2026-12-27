package net.guilhermejr.sistema.paiservice.api.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResumoResponse {

    private int emUso;
    private int acabou;
    private int comprar;
    private int emBreve;
    /** Controlados com alerta de receita (sem receita ou vencendo antes da compra). */
    private int receitas;

}
