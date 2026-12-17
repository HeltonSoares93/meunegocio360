package br.com.meunegocio360.core.venda.application;

import br.com.meunegocio360.core.cliente.domain.VerificadorVinculoCliente;
import br.com.meunegocio360.core.empresa.application.EmpresaAtiva;
import br.com.meunegocio360.core.venda.domain.VendaRepositorio;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class VerificadorVinculoClienteVenda implements VerificadorVinculoCliente {

  private final VendaRepositorio vendaRepositorio;
  private final EmpresaAtiva empresaAtiva;

  public VerificadorVinculoClienteVenda(
      VendaRepositorio vendaRepositorio, EmpresaAtiva empresaAtiva) {
    this.vendaRepositorio = vendaRepositorio;
    this.empresaAtiva = empresaAtiva;
  }

  @Override
  public boolean possuiVinculo(UUID clienteId) {
    return vendaRepositorio.existePorCliente(clienteId, empresaAtiva.obterId());
  }
}
