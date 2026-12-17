package br.com.meunegocio360.core.cliente.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface ConsultaCliente {

  Optional<ClienteResumo> buscarPorId(UUID empresaId, UUID id);

  Map<UUID, ClienteResumo> buscarPorIds(UUID empresaId, Collection<UUID> ids);

  List<UUID> buscarIdsPorNome(UUID empresaId, String nome);

  record ClienteResumo(UUID id, String nome, String documento, boolean ativo) {}
}
