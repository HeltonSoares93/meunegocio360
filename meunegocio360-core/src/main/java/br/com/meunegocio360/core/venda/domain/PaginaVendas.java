package br.com.meunegocio360.core.venda.domain;

import java.util.List;

public record PaginaVendas(
    List<Venda> content, int page, int size, long totalElements, int totalPages) {}
