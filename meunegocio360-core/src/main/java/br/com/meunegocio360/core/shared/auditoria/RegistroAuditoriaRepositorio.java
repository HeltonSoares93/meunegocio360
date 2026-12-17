package br.com.meunegocio360.core.shared.auditoria;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RegistroAuditoriaRepositorio {

  RegistroAuditoria salvar(RegistroAuditoria registro);

  List<RegistroAuditoria> listarPorEntidades(
      UUID empresaId, String entidade, Collection<UUID> entidadeIds);
}
