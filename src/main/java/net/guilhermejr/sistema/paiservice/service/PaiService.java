package net.guilhermejr.sistema.paiservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import net.guilhermejr.sistema.paiservice.api.request.CompraRequest;
import net.guilhermejr.sistema.paiservice.api.request.EstoqueRequest;
import net.guilhermejr.sistema.paiservice.api.request.MedicamentoRequest;
import net.guilhermejr.sistema.paiservice.api.request.ReceitaRequest;
import net.guilhermejr.sistema.paiservice.api.response.*;
import net.guilhermejr.sistema.paiservice.domain.entity.Compra;
import net.guilhermejr.sistema.paiservice.domain.entity.Medicamento;
import net.guilhermejr.sistema.paiservice.domain.entity.Receita;
import net.guilhermejr.sistema.paiservice.domain.enums.Situacao;
import net.guilhermejr.sistema.paiservice.domain.repository.CompraRepository;
import net.guilhermejr.sistema.paiservice.domain.repository.MedicamentoRepository;
import net.guilhermejr.sistema.paiservice.domain.repository.ReceitaRepository;
import net.guilhermejr.sistema.paiservice.exception.ExceptionDefault;
import net.guilhermejr.sistema.paiservice.exception.ExceptionNotFound;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Os dados não são por usuário: quem tem ROLE_PAI (a Camila e o Guilherme) vê e edita os mesmos
 * medicamentos, como no mae-service.
 */
@Log4j2
@RequiredArgsConstructor
@Service
public class PaiService {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Os em uso pela urgência (situação, depois a data limite), os suspensos no fim. */
    static final Comparator<MedicamentoResponse> URGENCIA = Comparator
            .comparing((MedicamentoResponse m) -> m.getSituacao().ordinal())
            .thenComparing(MedicamentoResponse::getComprarAte, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(m -> m.getNome().toLowerCase());

    private final MedicamentoRepository medicamentoRepository;
    private final CompraRepository compraRepository;
    private final ReceitaRepository receitaRepository;
    private final Clock relogio;

    // ---------------------------------------------------------------- painel

    @Transactional(readOnly = true)
    public PainelResponse painel() {

        LocalDate hoje = LocalDate.now(relogio);
        List<MedicamentoResponse> medicamentos = medicamentoRepository.findAllByOrderByNomeAsc().stream()
                .map(m -> resposta(m, hoje))
                .sorted(URGENCIA)
                .toList();

        return PainelResponse.builder()
                .hoje(hoje)
                .resumo(ResumoResponse.builder()
                        .emUso((int) medicamentos.stream().filter(MedicamentoResponse::isAtivo).count())
                        .acabou(contar(medicamentos, Situacao.ACABOU))
                        .comprar(contar(medicamentos, Situacao.COMPRAR))
                        .emBreve(contar(medicamentos, Situacao.EM_BREVE))
                        .receitas((int) medicamentos.stream().filter(m -> m.getAlertaReceita() != null).count())
                        .build())
                .medicamentos(medicamentos)
                .build();

    }

    private static int contar(List<MedicamentoResponse> medicamentos, Situacao situacao) {
        return (int) medicamentos.stream().filter(m -> m.getSituacao() == situacao).count();
    }

    static MedicamentoResponse resposta(Medicamento m, LocalDate hoje) {

        Estoque.Resultado estoque = Estoque.calcular(m, hoje);
        return MedicamentoResponse.builder()
                .id(m.getId())
                .nome(m.getNome())
                .concentracao(m.getConcentracao())
                .unidade(m.getUnidade())
                .unidadesPorEmbalagem(m.getUnidadesPorEmbalagem())
                .dose(m.getDose())
                .vezes(m.getVezes())
                .intervaloDias(m.getIntervaloDias())
                .horarios(m.getHorarios())
                .instrucoes(m.getInstrucoes())
                .controlado(m.isControlado())
                .folgaDias(m.getFolgaDias())
                .ativo(m.isAtivo())
                .observacao(m.getObservacao())
                .estoqueQuantidade(m.getEstoqueQuantidade())
                .estoqueData(m.getEstoqueData())
                .estoqueAutomatico(m.isEstoqueAutomatico())
                .estoqueAtual(estoque.atual())
                .embalagensAtuais(estoque.atual().divide(m.getUnidadesPorEmbalagem(), 1, RoundingMode.HALF_UP))
                .consumoDiario(estoque.consumoDiario())
                .diasRestantes(estoque.diasRestantes())
                .acabaEm(estoque.acabaEm())
                .comprarAte(estoque.comprarAte())
                .situacao(estoque.situacao())
                .proximaReceita(m.isControlado()
                        ? Receitas.proxima(m).map(PaiService::receita).orElse(null) : null)
                .receitasDisponiveis(m.isControlado() ? Receitas.disponiveis(m) : 0)
                .alertaReceita(Receitas.alerta(m, estoque, hoje))
                .ultimaCompra(m.getCompras().stream().map(Compra::getData).max(Comparator.naturalOrder()).orElse(null))
                .compras(m.getCompras().stream()
                        .sorted(Comparator.comparing(Compra::getData).thenComparing(Compra::getId).reversed())
                        .map(c -> CompraResponse.builder()
                                .id(c.getId())
                                .data(c.getData())
                                .embalagens(c.getEmbalagens())
                                .quantidade(c.getQuantidade())
                                .valor(c.getValor())
                                .receitaId(c.getReceita() != null ? c.getReceita().getId() : null)
                                .receitaEmissao(c.getReceita() != null ? c.getReceita().getEmissao() : null)
                                .observacao(c.getObservacao())
                                .contaNoEstoque(Estoque.compraConta(m, c))
                                .build())
                        .toList())
                .receitas(m.getReceitas().stream()
                        .sorted(Comparator.comparing(Receita::getEmissao).thenComparing(Receita::getId).reversed())
                        .map(PaiService::receita)
                        .toList())
                .build();

    }

    private static ReceitaResponse receita(Receita r) {
        return ReceitaResponse.builder()
                .id(r.getId())
                .emissao(r.getEmissao())
                .medico(r.getMedico())
                .observacao(r.getObservacao())
                .situacao(Receitas.situacao(r))
                .compraData(r.getCompra() != null ? r.getCompra().getData() : null)
                .build();
    }

    // ---------------------------------------------------------- medicamentos

    @Transactional
    public void inserirMedicamento(MedicamentoRequest request) {

        if (request.getEstoqueQuantidade() == null || request.getEstoqueData() == null) {
            throw new ExceptionDefault("Informe quanto há em estoque e em que dia foi contado.");
        }
        validarData(request.getEstoqueData(), "A data do estoque");
        validarNome(null, request);

        Medicamento medicamento = new Medicamento();
        preencher(medicamento, request);
        medicamento.setAtivo(request.getAtivo() == null || request.getAtivo());
        medicamento.setEstoqueQuantidade(request.getEstoqueQuantidade());
        medicamento.setEstoqueData(request.getEstoqueData());
        medicamento.setEstoqueEm(agora());
        medicamento.setEstoqueAutomatico(false);
        medicamentoRepository.save(medicamento);
        log.info("Medicamento cadastrado: {}", medicamento.descricao());

    }

    /**
     * Mudar a posologia ou suspender/retomar não pode recalcular o consumo passado com a regra
     * nova: antes, o estoque de hoje é gravado como ponto de partida automático.
     */
    @Transactional
    public void atualizarMedicamento(Long id, MedicamentoRequest request) {

        Medicamento medicamento = medicamento(id);
        validarNome(id, request);
        boolean ativo = request.getAtivo() == null || request.getAtivo();
        boolean mudouConsumo = medicamento.getDose().compareTo(request.getDose()) != 0
                || !medicamento.getVezes().equals(request.getVezes())
                || !medicamento.getIntervaloDias().equals(request.getIntervaloDias())
                || medicamento.isAtivo() != ativo;
        if (mudouConsumo) {
            consolidarEstoque(medicamento, LocalDate.now(relogio));
        }
        if (!request.getControlado() && medicamento.getReceitas().stream().anyMatch(r -> r.getCompra() == null)) {
            throw new ExceptionDefault("Há receitas não usadas deste medicamento: exclua-as antes de desmarcar \"controlado\".");
        }
        preencher(medicamento, request);
        medicamento.setAtivo(ativo);
        medicamentoRepository.save(medicamento);

    }

    /** Grava o estoque de hoje como ponto de partida automático. */
    void consolidarEstoque(Medicamento medicamento, LocalDate hoje) {
        if (hoje.isBefore(medicamento.getEstoqueData())) return;
        medicamento.setEstoqueQuantidade(Estoque.quantidadeEm(medicamento, hoje));
        medicamento.setEstoqueData(hoje);
        medicamento.setEstoqueEm(agora());
        medicamento.setEstoqueAutomatico(true);
    }

    /** Compras e receitas saem antes, em lote: carregadas, elas apontariam para o medicamento apagado. */
    @Transactional
    public void apagarMedicamento(Long id) {
        String descricao = medicamentoRepository.findById(id)
                .orElseThrow(() -> new ExceptionNotFound("Medicamento não encontrado."))
                .descricao();
        compraRepository.apagarDoMedicamento(id);
        receitaRepository.apagarDoMedicamento(id);
        medicamentoRepository.deleteById(id);
        log.info("Medicamento apagado: {}", descricao);
    }

    @Transactional
    public void conferirEstoque(Long id, EstoqueRequest request) {

        validarData(request.getData(), "A data da contagem");
        Medicamento medicamento = medicamento(id);
        medicamento.setEstoqueQuantidade(request.getQuantidade());
        medicamento.setEstoqueData(request.getData());
        medicamento.setEstoqueEm(agora());
        medicamento.setEstoqueAutomatico(false);
        medicamentoRepository.save(medicamento);
        log.info("Estoque conferido: {} com {} em {}", medicamento.descricao(), request.getQuantidade(), request.getData());

    }

    private Medicamento medicamento(Long id) {
        return medicamentoRepository.findComTudoById(id)
                .orElseThrow(() -> new ExceptionNotFound("Medicamento não encontrado."));
    }

    private void validarNome(Long id, MedicamentoRequest request) {
        String concentracao = semVazio(request.getConcentracao());
        boolean repetido = medicamentoRepository.findAllByNomeIgnoreCase(request.getNome().trim()).stream()
                .filter(m -> !m.getId().equals(id))
                .anyMatch(m -> Objects.equals(
                        m.getConcentracao() == null ? null : m.getConcentracao().toLowerCase(),
                        concentracao == null ? null : concentracao.toLowerCase()));
        if (repetido) {
            throw new ExceptionDefault("Medicamento já cadastrado.");
        }
    }

    private void preencher(Medicamento medicamento, MedicamentoRequest request) {
        medicamento.setNome(request.getNome().trim());
        medicamento.setConcentracao(semVazio(request.getConcentracao()));
        medicamento.setUnidade(request.getUnidade().trim().toLowerCase());
        medicamento.setUnidadesPorEmbalagem(request.getUnidadesPorEmbalagem());
        medicamento.setDose(request.getDose());
        medicamento.setVezes(request.getVezes());
        medicamento.setIntervaloDias(request.getIntervaloDias());
        medicamento.setHorarios(semVazio(request.getHorarios()));
        medicamento.setInstrucoes(semVazio(request.getInstrucoes()));
        medicamento.setControlado(request.getControlado());
        medicamento.setFolgaDias(request.getFolgaDias());
        medicamento.setObservacao(semVazio(request.getObservacao()));
    }

    // ---------------------------------------------------------------- compras

    @Transactional
    public void inserirCompra(Long medicamentoId, CompraRequest request) {

        Medicamento medicamento = medicamento(medicamentoId);
        validarData(request.getData(), "A data da compra");

        Compra compra = new Compra();
        compra.setMedicamento(medicamento);
        compra.setData(request.getData());
        compra.setEmbalagens(request.getEmbalagens());
        compra.setQuantidade(request.getQuantidade());
        compra.setValor(request.getValor());
        compra.setObservacao(semVazio(request.getObservacao()));
        compra.setReceita(receitaDaCompra(medicamento, request));
        compraRepository.save(compra);
        log.info("Compra lançada: {} com {} em {}", medicamento.descricao(), request.getQuantidade(), request.getData());

    }

    static Receita receitaDaCompra(Medicamento medicamento, CompraRequest request) {

        if (!medicamento.isControlado()) {
            if (request.getReceitaId() != null) {
                throw new ExceptionDefault("Este medicamento não é controlado: a compra não usa receita.");
            }
            return null;
        }
        if (request.getReceitaId() == null) {
            throw new ExceptionDefault("Medicamento controlado: escolha a receita usada na compra.");
        }
        Receita receita = medicamento.getReceitas().stream()
                .filter(r -> r.getId().equals(request.getReceitaId()))
                .findFirst()
                .orElseThrow(() -> new ExceptionDefault("Receita não encontrada neste medicamento."));
        if (receita.getCompra() != null) {
            throw new ExceptionDefault("Essa receita já foi usada na compra de "
                    + receita.getCompra().getData().format(DATA_BR) + ".");
        }
        if (request.getData().isBefore(receita.getEmissao())) {
            throw new ExceptionDefault("A compra não pode ser antes da emissão da receita ("
                    + receita.getEmissao().format(DATA_BR) + ").");
        }
        return receita;

    }

    /**
     * Uma compra que entrou num ponto automático (o serviço o calculou já com ela) sai também do
     * ponto. Numa contagem feita à mão, não: o que estava no armário foi contado de qualquer jeito.
     */
    @Transactional
    public void apagarCompra(Long medicamentoId, Long compraId) {

        Medicamento medicamento = medicamento(medicamentoId);
        Compra compra = compraRepository.findByIdAndMedicamentoId(compraId, medicamentoId)
                .orElseThrow(() -> new ExceptionNotFound("Compra não encontrada."));
        if (medicamento.isEstoqueAutomatico() && !Estoque.compraConta(medicamento, compra)) {
            BigDecimal resto = medicamento.getEstoqueQuantidade().subtract(compra.getQuantidade());
            medicamento.setEstoqueQuantidade(resto.signum() < 0 ? BigDecimal.ZERO : resto);
            medicamentoRepository.save(medicamento);
        }
        medicamento.getCompras().remove(compra);
        compraRepository.delete(compra);

    }

    // --------------------------------------------------------------- receitas

    @Transactional
    public void inserirReceita(Long medicamentoId, ReceitaRequest request) {

        Medicamento medicamento = medicamento(medicamentoId);
        if (!medicamento.isControlado()) {
            throw new ExceptionDefault("Só medicamentos controlados têm receita aqui.");
        }
        Receita receita = new Receita();
        receita.setMedicamento(medicamento);
        preencher(receita, request);
        receitaRepository.save(receita);

    }

    @Transactional
    public void atualizarReceita(Long medicamentoId, Long receitaId, ReceitaRequest request) {

        Receita receita = receita(medicamentoId, receitaId);
        Compra compra = receita.getCompra();
        if (compra != null && compra.getData().isBefore(request.getEmissao())) {
            throw new ExceptionDefault("Essa receita foi usada na compra de " + compra.getData().format(DATA_BR)
                    + ": a emissão não pode ser depois dela.");
        }
        preencher(receita, request);
        receitaRepository.save(receita);

    }

    @Transactional
    public void apagarReceita(Long medicamentoId, Long receitaId) {

        Receita receita = receita(medicamentoId, receitaId);
        if (receita.getCompra() != null) {
            throw new ExceptionDefault("Essa receita foi usada na compra de "
                    + receita.getCompra().getData().format(DATA_BR) + ": exclua a compra antes.");
        }
        receitaRepository.delete(receita);

    }

    private Receita receita(Long medicamentoId, Long receitaId) {
        return receitaRepository.findByIdAndMedicamentoId(receitaId, medicamentoId)
                .orElseThrow(() -> new ExceptionNotFound("Receita não encontrada."));
    }

    private void preencher(Receita receita, ReceitaRequest request) {
        validarData(request.getEmissao(), "A emissão da receita");
        receita.setEmissao(request.getEmissao());
        receita.setMedico(semVazio(request.getMedico()));
        receita.setObservacao(semVazio(request.getObservacao()));
    }

    // ------------------------------------------------------------------ apoio

    private void validarData(LocalDate data, String campo) {
        if (data.isAfter(LocalDate.now(relogio))) {
            throw new ExceptionDefault(campo + " não pode ser no futuro.");
        }
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(relogio.withZone(ZoneOffset.UTC));
    }

    private static String semVazio(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

}
