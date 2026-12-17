package br.com.meunegocio360.core.cliente.application;

import br.com.meunegocio360.core.cliente.domain.Cliente;
import br.com.meunegocio360.core.cliente.domain.ClienteRepositorio;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaClienteService implements ConsultaCliente {

  private final ClienteRepositorio clienteRepositorio;

  public ConsultaClienteService(ClienteRepositorio clienteRepositorio) {
    this.clienteRepositorio = clienteRepositorio;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<ClienteResumo> buscarPorId(UUID empresaId, UUID id) {
    return clienteRepositorio
        .buscarPorIdEEmpresa(id, empresaId)
        .map(ConsultaClienteService::resumo);
  }

  @Override
  @Transactional(readOnly = true)
  public Map<UUID, ClienteResumo> buscarPorIds(UUID empresaId, Collection<UUID> ids) {
    Map<UUID, ClienteResumo> resultado = new LinkedHashMap<>();
    ids.stream()
        .distinct()
        .forEach(
            id ->
                clienteRepositorio
                    .buscarPorIdEEmpresa(id, empresaId)
                    .map(ConsultaClienteService::resumo)
                    .ifPresent(cliente -> resultado.put(id, cliente)));
    return resultado;
  }

  @Override
  @Transactional(readOnly = true)
  public List<UUID> buscarIdsPorNome(UUID empresaId, String nome) {
    if (nome == null || nome.isBlank()) {
      return List.of();
    }
    return clienteRepositorio.buscarIdsPorNome(empresaId, nome.trim());
  }

  private static ClienteResumo resumo(Cliente cliente) {
    return new ClienteResumo(
        cliente.getId(), cliente.getNome(), cliente.getDocumento(), cliente.isAtivo());
  }
}
