package br.com.meunegocio360.core.shared.auditoria;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataRegistroAuditoriaRepository
    extends JpaRepository<RegistroAuditoria, UUID> {

  @Query(
      "select r from RegistroAuditoria r "
          + "where r.empresaId = :empresaId "
          + "and r.entidade = :entidade "
          + "and r.entidadeId in :entidadeIds "
          + "order by r.ocorridoEm asc")
  List<RegistroAuditoria> listarPorEntidades(
      @Param("empresaId") UUID empresaId,
      @Param("entidade") String entidade,
      @Param("entidadeIds") Collection<UUID> entidadeIds);
}
