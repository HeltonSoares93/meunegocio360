package br.com.meunegocio360.core.venda.api;

import br.com.meunegocio360.core.venda.domain.StatusVenda;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VendaResponse(
    UUID id,
    Integer numero,
    StatusVenda status,
    VendaClienteResponse cliente,
    LocalDate dataVenda,
    String observacao,
    List<ItemVendaResponse> itens,
    String total,
    Instant confirmadaEm,
    UsuarioResumoResponse confirmadaPor,
    Instant canceladaEm,
    UsuarioResumoResponse canceladaPor,
    String motivoCancelamento,
    List<ContaReceberVendaResponse> contasReceber,
    List<HistoricoVendaResponse> historico,
    Instant criadoEm,
    Instant atualizadoEm,
    long versao) {}
