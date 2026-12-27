package net.guilhermejr.sistema.paiservice.api.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class PainelResponse {

    /** Hoje na Bahia: a aba usa como padrão dos formulários. */
    private LocalDate hoje;
    private ResumoResponse resumo;
    /** Os em uso do mais urgente para o mais tranquilo, depois os suspensos por nome. */
    private List<MedicamentoResponse> medicamentos;

}
