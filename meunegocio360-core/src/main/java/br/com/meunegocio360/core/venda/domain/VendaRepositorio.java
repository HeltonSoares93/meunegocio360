package br.com.meunegocio360.core.venda.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface VendaRepositorio {

  PaginaVendas listar(
      UUID empresaId,
      StatusVenda status,
      UUID clienteId,
      LocalDate de,
      LocalDate ate,
      boolean buscaInformada,
      Integer numeroExato,
      Collection<UUID> clientesPorNome,
      int page,
      int size,
      String sort);

  Optional<Venda> buscarPorIdEEmpresa(UUID id, UUID empresaId);

  Venda salvar(Venda venda);

  void excluir(Venda venda);

  boolean existePorCliente(UUID clienteId, UUID empresaId);

  boolean existePorItemCatalogo(UUID itemCatalogoId, UUID empresaId);
}
