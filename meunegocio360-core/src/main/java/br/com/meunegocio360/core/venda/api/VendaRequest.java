package br.com.meunegocio360.core.venda.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VendaRequest(
    @NotNull(message = "é obrigatório") UUID clienteId,
    LocalDate dataVenda,
    @Size(max = 500, message = "deve conter no máximo 500 caracteres") String observacao,
    @Size(max = 100, message = "deve conter no máximo 100 itens")
        List<@NotNull(message = "não pode ser nulo") @Valid ItemVendaRequest> itens) {

  public VendaRequest {
    observacao = trimOpcional(observacao);
    itens = itens == null ? List.of() : itens;
  }

  private static String trimOpcional(String valor) {
    if (valor == null) {
      return null;
    }
    String ajustado = valor.trim();
    return ajustado.isEmpty() ? null : ajustado;
  }
}
