package net.guilhermejr.sistema.paiservice.api.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import net.guilhermejr.sistema.paiservice.api.request.CompraRequest;
import net.guilhermejr.sistema.paiservice.api.request.EstoqueRequest;
import net.guilhermejr.sistema.paiservice.api.request.MedicamentoRequest;
import net.guilhermejr.sistema.paiservice.api.request.ReceitaRequest;
import net.guilhermejr.sistema.paiservice.api.response.PainelResponse;
import net.guilhermejr.sistema.paiservice.service.PaiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** As escritas não devolvem corpo: a aba recarrega o painel, onde tudo é recalculado. */
@Log4j2
@RequiredArgsConstructor
@RestController
@PreAuthorize("hasAnyRole('PAI')")
public class PaiController {

    private final PaiService paiService;

    @GetMapping("/painel")
    public ResponseEntity<PainelResponse> painel() {

        log.info("Montando o painel dos medicamentos do pai");
        return ResponseEntity.ok(paiService.painel());

    }

    @PostMapping("/medicamentos")
    public ResponseEntity<Void> inserirMedicamento(@Valid @RequestBody MedicamentoRequest request) {

        log.info("Inserindo medicamento: {}", request);
        paiService.inserirMedicamento(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();

    }

    @PutMapping("/medicamentos/{id}")
    public ResponseEntity<Void> atualizarMedicamento(@PathVariable Long id, @Valid @RequestBody MedicamentoRequest request) {

        log.info("Atualizando medicamento {}: {}", id, request);
        paiService.atualizarMedicamento(id, request);
        return ResponseEntity.noContent().build();

    }

    @DeleteMapping("/medicamentos/{id}")
    public ResponseEntity<Void> apagarMedicamento(@PathVariable Long id) {

        log.info("Apagando medicamento {}", id);
        paiService.apagarMedicamento(id);
        return ResponseEntity.noContent().build();

    }

    @PutMapping("/medicamentos/{id}/estoque")
    public ResponseEntity<Void> conferirEstoque(@PathVariable Long id, @Valid @RequestBody EstoqueRequest request) {

        log.info("Conferindo estoque do medicamento {}: {}", id, request);
        paiService.conferirEstoque(id, request);
        return ResponseEntity.noContent().build();

    }

    @PostMapping("/medicamentos/{id}/compras")
    public ResponseEntity<Void> inserirCompra(@PathVariable Long id, @Valid @RequestBody CompraRequest request) {

        log.info("Inserindo compra do medicamento {}: {}", id, request);
        paiService.inserirCompra(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();

    }

    @DeleteMapping("/medicamentos/{id}/compras/{compraId}")
    public ResponseEntity<Void> apagarCompra(@PathVariable Long id, @PathVariable Long compraId) {

        log.info("Apagando compra {} do medicamento {}", compraId, id);
        paiService.apagarCompra(id, compraId);
        return ResponseEntity.noContent().build();

    }

    @PostMapping("/medicamentos/{id}/receitas")
    public ResponseEntity<Void> inserirReceita(@PathVariable Long id, @Valid @RequestBody ReceitaRequest request) {

        log.info("Inserindo receita do medicamento {}: {}", id, request);
        paiService.inserirReceita(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();

    }

    @PutMapping("/medicamentos/{id}/receitas/{receitaId}")
    public ResponseEntity<Void> atualizarReceita(@PathVariable Long id, @PathVariable Long receitaId,
                                                 @Valid @RequestBody ReceitaRequest request) {

        log.info("Atualizando receita {} do medicamento {}: {}", receitaId, id, request);
        paiService.atualizarReceita(id, receitaId, request);
        return ResponseEntity.noContent().build();

    }

    @DeleteMapping("/medicamentos/{id}/receitas/{receitaId}")
    public ResponseEntity<Void> apagarReceita(@PathVariable Long id, @PathVariable Long receitaId) {

        log.info("Apagando receita {} do medicamento {}", receitaId, id);
        paiService.apagarReceita(id, receitaId);
        return ResponseEntity.noContent().build();

    }

}
