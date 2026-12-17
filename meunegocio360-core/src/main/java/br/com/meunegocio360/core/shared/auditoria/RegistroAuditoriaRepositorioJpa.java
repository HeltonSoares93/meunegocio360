package br.com.meunegocio360.core.shared.auditoria;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class RegistroAuditoriaRepositorioJpa implements RegistroAuditoriaRepositorio {

  private final SpringDataRegistroAuditoriaRepository repository;

  public RegistroAuditoriaRepositorioJpa(SpringDataRegistroAuditoriaRepository repository) {
    this.repository = repository;
  }

  @Override
  public RegistroAuditoria salvar(RegistroAuditoria registro) {
    return repository.saveAndFlush(registro);
  }

  @Override
  public List<RegistroAuditoria> listarPorEntidades(
      UUID empresaId, String entidade, Collection<UUID> entidadeIds) {
    if (entidadeIds.isEmpty()) {
      return List.of();
    }
    return repository.listarPorEntidades(empresaId, entidade, entidadeIds);
  }
}
