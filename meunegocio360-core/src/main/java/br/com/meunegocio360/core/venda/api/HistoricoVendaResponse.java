package br.com.meunegocio360.core.venda.api;

import java.time.Instant;

public record HistoricoVendaResponse(
    String acao, String usuario, Instant ocorridoEm, String detalhe) {}
