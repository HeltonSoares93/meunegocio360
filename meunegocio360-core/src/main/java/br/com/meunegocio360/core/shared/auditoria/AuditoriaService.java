package br.com.meunegocio360.core.shared.auditoria;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

  private final RegistroAuditoriaRepositorio registroRepositorio;

  public AuditoriaService(RegistroAuditoriaRepositorio registroRepositorio) {
    this.registroRepositorio = registroRepositorio;
  }

  @Transactional
  public void registrar(
      UUID empresaId,
      String entidade,
      UUID entidadeId,
      String acao,
      UUID usuarioId,
      Instant ocorridoEm,
      String detalhe) {
    registroRepositorio.salvar(
        new RegistroAuditoria(
            empresaId, entidade, entidadeId, acao, usuarioId, ocorridoEm, detalhe));
  }

  @Transactional(readOnly = true)
  public Map<UUID, List<RegistroAuditoriaResumo>> listarPorEntidades(
      UUID empresaId, String entidade, Collection<UUID> entidadeIds) {
    Map<UUID, List<RegistroAuditoriaResumo>> resultado = new LinkedHashMap<>();
    registroRepositorio
        .listarPorEntidades(empresaId, entidade, entidadeIds)
        .forEach(
            registro ->
                resultado
                    .computeIfAbsent(registro.getEntidadeId(), id -> new java.util.ArrayList<>())
                    .add(
                        new RegistroAuditoriaResumo(
                            registro.getUsuarioId(),
                            registro.getAcao(),
                            registro.getOcorridoEm(),
                            registro.getDetalhe())));
    return resultado;
  }

  public record RegistroAuditoriaResumo(
      UUID usuarioId, String acao, Instant ocorridoEm, String detalhe) {}
}
