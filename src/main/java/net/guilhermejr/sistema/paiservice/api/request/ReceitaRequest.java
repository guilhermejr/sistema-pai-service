package net.guilhermejr.sistema.paiservice.api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ReceitaRequest {

    @NotNull
    private LocalDate emissao;

    @Size(max = 100)
    private String medico;

    @Size(max = 500)
    private String observacao;

}
