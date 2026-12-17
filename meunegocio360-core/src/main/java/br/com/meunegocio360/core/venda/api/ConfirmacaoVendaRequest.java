package br.com.meunegocio360.core.venda.api;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ConfirmacaoVendaRequest(
    @NotNull(message = "é obrigatório") Long versao,
    Integer parcelas,
    LocalDate primeiroVencimento) {}
