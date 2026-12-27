package net.guilhermejr.sistema.paiservice.domain.repository;

import net.guilhermejr.sistema.paiservice.domain.entity.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    Optional<Compra> findByIdAndMedicamentoId(Long id, Long medicamentoId);

    /** Ao apagar o medicamento: em lote, antes dele (compras antes das receitas, por causa da chave). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Compra x where x.medicamento.id = :medicamentoId")
    void apagarDoMedicamento(Long medicamentoId);

}
