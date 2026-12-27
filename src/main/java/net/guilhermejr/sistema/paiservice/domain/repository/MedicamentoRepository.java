package net.guilhermejr.sistema.paiservice.domain.repository;

import net.guilhermejr.sistema.paiservice.domain.entity.Medicamento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedicamentoRepository extends JpaRepository<Medicamento, Long> {

    @EntityGraph(attributePaths = {"compras", "receitas", "receitas.compra"})
    List<Medicamento> findAllByOrderByNomeAsc();

    @EntityGraph(attributePaths = {"compras", "receitas", "receitas.compra"})
    Optional<Medicamento> findComTudoById(Long id);

    List<Medicamento> findAllByNomeIgnoreCase(String nome);

}
