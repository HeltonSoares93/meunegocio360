package br.com.meunegocio360.core.venda.infra.persistence;

import br.com.meunegocio360.core.venda.domain.Venda;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataVendaRepository
    extends JpaRepository<Venda, UUID>, JpaSpecificationExecutor<Venda> {

  Optional<Venda> findByIdAndEmpresaId(UUID id, UUID empresaId);

  boolean existsByEmpresaIdAndClienteId(UUID empresaId, UUID clienteId);

  @Query(
      "select count(i) > 0 from ItemVenda i "
          + "where i.empresaId = :empresaId and i.itemCatalogoId = :itemCatalogoId")
  boolean existePorItemCatalogo(
      @Param("empresaId") UUID empresaId, @Param("itemCatalogoId") UUID itemCatalogoId);
}
