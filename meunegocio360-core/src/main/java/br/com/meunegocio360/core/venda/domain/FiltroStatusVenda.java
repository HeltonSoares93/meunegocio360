package br.com.meunegocio360.core.venda.domain;

public enum FiltroStatusVenda {
  RASCUNHO,
  CONFIRMADA,
  CANCELADA,
  TODAS;

  public StatusVenda statusOuNulo() {
    return this == TODAS ? null : StatusVenda.valueOf(name());
  }
}
