package net.guilhermejr.sistema.paiservice.api.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class CompraRequest {

    @NotNull
    private LocalDate data;

    @Min(1)
    @Max(1000)
    private Integer embalagens;

    /** Unidades que entram no estoque. */
    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal quantidade;

    @DecimalMin("0")
    @Digits(integer = 7, fraction = 2)
    private BigDecimal valor;

    /** Obrigatória nos controlados: a receita que a farmácia reteve. */
    private Long receitaId;

    @Size(max = 500)
    private String observacao;

}
