package br.com.meunegocio360.core.venda.application;

import br.com.meunegocio360.core.catalogo.domain.VerificadorVinculoItem;
import br.com.meunegocio360.core.empresa.application.EmpresaAtiva;
import br.com.meunegocio360.core.venda.domain.VendaRepositorio;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class VerificadorVinculoItemVenda implements VerificadorVinculoItem {

  private final VendaRepositorio vendaRepositorio;
  private final EmpresaAtiva empresaAtiva;

  public VerificadorVinculoItemVenda(VendaRepositorio vendaRepositorio, EmpresaAtiva empresaAtiva) {
    this.vendaRepositorio = vendaRepositorio;
    this.empresaAtiva = empresaAtiva;
  }

  @Override
  public boolean possuiVinculo(UUID itemId) {
    return vendaRepositorio.existePorItemCatalogo(itemId, empresaAtiva.obterId());
  }
}
