package br.com.meunegocio360.core.venda.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ContasReceberDaVenda {

  List<ContaReceberResumo> gerar(DadosGeracao dados);

  void cancelar(DadosCancelamento dados);

  List<ContaReceberResumo> resumir(UUID empresaId, Collection<UUID> vendaIds);

  record DadosGeracao(
      UUID empresaId,
      UUID vendaId,
      UUID clienteId,
      int numeroVenda,
      BigDecimal total,
      LocalDate dataVenda,
      List<ParcelaVenda> parcelas,
      UUID usuarioId,
      Instant confirmadaEm) {}

  record DadosCancelamento(
      UUID empresaId, UUID vendaId, UUID usuarioId, String motivo, Instant canceladaEm) {}

  record ContaReceberResumo(
      UUID vendaId,
      UUID id,
      int parcela,
      int totalParcelas,
      BigDecimal valor,
      LocalDate vencimento) {}
}
