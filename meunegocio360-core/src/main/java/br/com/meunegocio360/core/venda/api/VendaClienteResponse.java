package br.com.meunegocio360.core.venda.api;

import java.util.UUID;

public record VendaClienteResponse(UUID id, String nome, String documento) {}
