package br.com.meunegocio360.core.venda.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CancelamentoVendaRequest(
    @NotNull(message = "é obrigatório") Long versao,
    @NotBlank(message = "é obrigatório")
        @Size(min = 5, max = 300, message = "deve conter de 5 a 300 caracteres")
        String motivo) {

  public CancelamentoVendaRequest {
    motivo = motivo == null ? null : motivo.trim();
  }
}
