package net.guilhermejr.sistema.paiservice.api.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cadastro e edição. O estoque inicial ({@code estoqueQuantidade} e {@code estoqueData}) só é lido
 * na inclusão; depois, o estoque muda por "Conferir estoque" (PUT /medicamentos/{id}/estoque).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class MedicamentoRequest {

    @NotBlank
    @Size(max = 100)
    private String nome;

    @Size(max = 50)
    private String concentracao;

    @NotBlank
    @Size(max = 20)
    private String unidade;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 7, fraction = 2)
    private BigDecimal unidadesPorEmbalagem;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 7, fraction = 2)
    private BigDecimal dose;

    @NotNull
    @Min(1)
    @Max(24)
    private Integer vezes;

    @NotNull
    @Min(1)
    @Max(365)
    private Integer intervaloDias;

    @Size(max = 100)
    private String horarios;

    @Size(max = 500)
    private String instrucoes;

    @NotNull
    private Boolean controlado;

    @NotNull
    @Min(0)
    @Max(90)
    private Integer folgaDias;

    /** null = em uso. */
    private Boolean ativo;

    @Size(max = 500)
    private String observacao;

    @DecimalMin("0")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal estoqueQuantidade;

    private LocalDate estoqueData;

}
