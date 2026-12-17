package br.com.meunegocio360.core.venda.api;

import java.util.List;

public record PaginaVendasResponse(
    List<VendaResponse> content, int page, int size, long totalElements, int totalPages) {}
