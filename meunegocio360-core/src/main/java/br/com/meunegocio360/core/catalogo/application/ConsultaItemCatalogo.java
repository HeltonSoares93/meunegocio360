package br.com.meunegocio360.core.catalogo.application;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface ConsultaItemCatalogo {

  Map<UUID, ItemResumo> buscarPorIds(UUID empresaId, Collection<UUID> ids);

  record ItemResumo(
      UUID id,
      String tipo,
      String codigo,
      String nome,
      String unidade,
      BigDecimal preco,
      boolean ativo) {}
}
