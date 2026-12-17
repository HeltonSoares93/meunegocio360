package br.com.meunegocio360.core.venda.api;

import java.util.UUID;

public record ItemVendaResponse(
    UUID id,
    UUID itemCatalogoId,
    String codigo,
    String nome,
    String tipo,
    String unidade,
    String quantidade,
    String precoUnitario,
    String total) {}
