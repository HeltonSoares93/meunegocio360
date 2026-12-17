package br.com.meunegocio360.core.venda.api;

import java.time.LocalDate;
import java.util.UUID;

public record ContaReceberVendaResponse(
    UUID id, int parcela, int totalParcelas, String valor, LocalDate vencimento) {}
