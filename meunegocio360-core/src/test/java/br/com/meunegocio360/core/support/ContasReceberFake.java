package br.com.meunegocio360.core.support;

import br.com.meunegocio360.core.venda.domain.ContasReceberDaVenda;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ContasReceberFake implements ContasReceberDaVenda {

  private final List<DadosGeracao> geracoes = Collections.synchronizedList(new ArrayList<>());
  private final List<DadosCancelamento> cancelamentos =
      Collections.synchronizedList(new ArrayList<>());
  private final Map<UUID, List<ContaReceberResumo>> contasPorVenda = new ConcurrentHashMap<>();

  @Override
  public List<ContaReceberResumo> gerar(DadosGeracao dados) {
    geracoes.add(dados);
    List<ContaReceberResumo> contas =
        dados.parcelas().stream()
            .map(
                parcela ->
                    new ContaReceberResumo(
                        dados.vendaId(),
                        UUID.randomUUID(),
                        parcela.numero(),
                        parcela.totalParcelas(),
                        parcela.valor(),
                        parcela.vencimento()))
            .toList();
    contasPorVenda.put(dados.vendaId(), contas);
    return contas;
  }

  @Override
  public void cancelar(DadosCancelamento dados) {
    cancelamentos.add(dados);
  }

  @Override
  public List<ContaReceberResumo> resumir(UUID empresaId, Collection<UUID> vendaIds) {
    return vendaIds.stream()
        .flatMap(vendaId -> contasPorVenda.getOrDefault(vendaId, List.of()).stream())
        .toList();
  }

  public List<DadosGeracao> geracoes() {
    return List.copyOf(geracoes);
  }

  public List<DadosCancelamento> cancelamentos() {
    return List.copyOf(cancelamentos);
  }
}
