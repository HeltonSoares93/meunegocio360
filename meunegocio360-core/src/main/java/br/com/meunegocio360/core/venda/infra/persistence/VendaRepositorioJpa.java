package br.com.meunegocio360.core.venda.infra.persistence;

import br.com.meunegocio360.core.venda.domain.PaginaVendas;
import br.com.meunegocio360.core.venda.domain.StatusVenda;
import br.com.meunegocio360.core.venda.domain.Venda;
import br.com.meunegocio360.core.venda.domain.VendaRepositorio;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class VendaRepositorioJpa implements VendaRepositorio {

  private final SpringDataVendaRepository repository;

  public VendaRepositorioJpa(SpringDataVendaRepository repository) {
    this.repository = repository;
  }

  @Override
  public PaginaVendas listar(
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
      String sort) {
    Specification<Venda> filtro =
        (root, query, cb) -> {
          List<Predicate> predicados = new ArrayList<>();
          predicados.add(cb.equal(root.get("empresaId"), empresaId));
          if (status != null) {
            predicados.add(cb.equal(root.get("status"), status));
          }
          if (clienteId != null) {
            predicados.add(cb.equal(root.get("clienteId"), clienteId));
          }
          if (de != null) {
            predicados.add(cb.greaterThanOrEqualTo(root.get("dataVenda"), de));
          }
          if (ate != null) {
            predicados.add(cb.lessThanOrEqualTo(root.get("dataVenda"), ate));
          }
          if (buscaInformada) {
            Predicate porNumero =
                numeroExato == null ? cb.disjunction() : cb.equal(root.get("numero"), numeroExato);
            Predicate porCliente =
                clientesPorNome == null || clientesPorNome.isEmpty()
                    ? cb.disjunction()
                    : root.get("clienteId").in(clientesPorNome);
            predicados.add(cb.or(porNumero, porCliente));
          }
          return cb.and(predicados.toArray(Predicate[]::new));
        };

    Page<Venda> resultado = repository.findAll(filtro, PageRequest.of(page, size, ordenacao(sort)));
    return new PaginaVendas(
        resultado.getContent(),
        resultado.getNumber(),
        resultado.getSize(),
        resultado.getTotalElements(),
        resultado.getTotalPages());
  }

  @Override
  public Optional<Venda> buscarPorIdEEmpresa(UUID id, UUID empresaId) {
    return repository.findByIdAndEmpresaId(id, empresaId);
  }

  @Override
  public Venda salvar(Venda venda) {
    return repository.saveAndFlush(venda);
  }

  @Override
  public void excluir(Venda venda) {
    repository.delete(venda);
    repository.flush();
  }

  @Override
  public boolean existePorCliente(UUID clienteId, UUID empresaId) {
    return repository.existsByEmpresaIdAndClienteId(empresaId, clienteId);
  }

  @Override
  public boolean existePorItemCatalogo(UUID itemCatalogoId, UUID empresaId) {
    return repository.existePorItemCatalogo(empresaId, itemCatalogoId);
  }

  private static Sort ordenacao(String sort) {
    String[] partes = sort.split(",", 2);
    String campo = partes[0];
    Sort.Direction direcao =
        partes.length == 2 && "desc".equalsIgnoreCase(partes[1])
            ? Sort.Direction.DESC
            : Sort.Direction.ASC;
    if (partes.length == 2) {
      direcao = Sort.Direction.fromString(partes[1].toLowerCase(Locale.ROOT));
    }
    return Sort.by(direcao, campo);
  }
}
