package br.com.meunegocio360.core.catalogo.application;

import br.com.meunegocio360.core.catalogo.domain.ItemCatalogo;
import br.com.meunegocio360.core.catalogo.domain.ItemCatalogoRepositorio;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaItemCatalogoService implements ConsultaItemCatalogo {

  private final ItemCatalogoRepositorio itemRepositorio;

  public ConsultaItemCatalogoService(ItemCatalogoRepositorio itemRepositorio) {
    this.itemRepositorio = itemRepositorio;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<UUID, ItemResumo> buscarPorIds(UUID empresaId, Collection<UUID> ids) {
    Map<UUID, ItemResumo> resultado = new LinkedHashMap<>();
    ids.stream()
        .distinct()
        .forEach(
            id ->
                itemRepositorio
                    .buscarPorIdEEmpresa(id, empresaId)
                    .map(ConsultaItemCatalogoService::resumo)
                    .ifPresent(item -> resultado.put(id, item)));
    return resultado;
  }

  private static ItemResumo resumo(ItemCatalogo item) {
    return new ItemResumo(
        item.getId(),
        item.getTipo().name(),
        item.getCodigo(),
        item.getNome(),
        item.getUnidade(),
        item.getPreco(),
        item.isAtivo());
  }
}
