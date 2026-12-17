package br.com.meunegocio360.core.venda.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ItemVendaRequest(
    @NotNull(message = "é obrigatório") UUID itemCatalogoId,
    @NotBlank(message = "é obrigatório") String quantidade,
    String precoUnitario) {

  public ItemVendaRequest {
    quantidade = trim(quantidade);
    precoUnitario = trimOpcional(precoUnitario);
  }

  private static String trim(String valor) {
    return valor == null ? null : valor.trim();
  }

  private static String trimOpcional(String valor) {
    String ajustado = trim(valor);
    return ajustado == null ? null : ajustado;
  }
}
