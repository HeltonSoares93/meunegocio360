package br.com.meunegocio360.core.venda.api;

import br.com.meunegocio360.core.shared.error.ProblemResponse;
import br.com.meunegocio360.core.venda.application.VendaService;
import br.com.meunegocio360.core.venda.domain.FiltroStatusVenda;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/vendas")
@Tag(name = "Vendas", description = "Registro, confirmação, cancelamento e consulta de vendas.")
@SecurityRequirement(name = "bearerAuth")
public class VendaController {

  private final VendaService vendaService;

  public VendaController(VendaService vendaService) {
    this.vendaService = vendaService;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Listar vendas paginadas com filtros combináveis.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Página de vendas.",
        content = @Content(schema = @Schema(implementation = PaginaVendasResponse.class))),
    @ApiResponse(
        responseCode = "400",
        description = "Filtro, paginação ou ordenação inválidos.",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemResponse.class),
                examples =
                    @ExampleObject(value = "{\"code\":\"VALIDATION_ERROR\",\"status\":400}"))),
    @ApiResponse(
        responseCode = "403",
        description = "Perfil sem permissão.",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemResponse.class),
                examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"status\":403}"))),
    @ApiResponse(
        responseCode = "422",
        description = "Não há empresa ativa.",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemResponse.class),
                examples =
                    @ExampleObject(value = "{\"code\":\"COMPANY_NOT_ACTIVE\",\"status\":422}")))
  })
  public PaginaVendasResponse listar(
      @Parameter(description = "Busca por número exato ou nome do cliente.")
          @RequestParam(required = false)
          String q,
      @Parameter(description = "Situação da venda; padrão TODAS.")
          @RequestParam(defaultValue = "TODAS")
          FiltroStatusVenda status,
      @RequestParam(required = false) UUID clienteId,
      @Parameter(description = "Data inicial inclusiva no formato AAAA-MM-DD.")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate de,
      @Parameter(description = "Data final inclusiva no formato AAAA-MM-DD.")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate ate,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @Parameter(description = "Campos permitidos: dataVenda, numero, total ou criadoEm.")
          @RequestParam(defaultValue = "dataVenda,desc")
          String sort) {
    return vendaService.listar(q, status, clienteId, de, ate, page, size, sort);
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Criar venda em rascunho.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Venda criada.",
        headers = @Header(name = "Location", description = "URI da venda criada."),
        content =
            @Content(
                schema = @Schema(implementation = VendaResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            "{\"id\":\"0b6c3f4e-8d21-4a77-9c1e-5a2d7e9f1a30\",\"numero\":null,\"status\":\"RASCUNHO\",\"total\":\"374.75\"}"))),
    @ApiResponse(responseCode = "400", description = "Dados inválidos."),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão."),
    @ApiResponse(responseCode = "422", description = "Empresa, cliente ou item inválido.")
  })
  public ResponseEntity<VendaResponse> cadastrar(@Valid @RequestBody VendaRequest request) {
    VendaResponse venda = vendaService.cadastrar(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequestUri()
            .path("/{id}")
            .buildAndExpand(venda.id())
            .toUri();
    return ResponseEntity.created(location).body(venda);
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Consultar venda com itens, contas a receber e histórico.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Venda encontrada.",
        content = @Content(schema = @Schema(implementation = VendaResponse.class))),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão."),
    @ApiResponse(
        responseCode = "404",
        description = "Venda inexistente nesta empresa.",
        content =
            @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemResponse.class),
                examples = @ExampleObject(value = "{\"code\":\"SALE_NOT_FOUND\",\"status\":404}")))
  })
  public VendaResponse consultar(@PathVariable UUID id) {
    return vendaService.consultar(id);
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Atualizar rascunho, substituindo os itens e exigindo versão atual.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Rascunho atualizado."),
    @ApiResponse(responseCode = "400", description = "Dados inválidos."),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão."),
    @ApiResponse(responseCode = "404", description = "Venda inexistente."),
    @ApiResponse(responseCode = "409", description = "Versão desatualizada."),
    @ApiResponse(
        responseCode = "422",
        description = "Situação incompatível ou cliente/item inválido.")
  })
  public VendaResponse atualizar(
      @PathVariable UUID id, @Valid @RequestBody AtualizarVendaRequest request) {
    return vendaService.atualizar(id, request);
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Excluir venda somente em rascunho.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Rascunho excluído."),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão."),
    @ApiResponse(responseCode = "404", description = "Venda inexistente."),
    @ApiResponse(responseCode = "422", description = "Venda fora do status RASCUNHO.")
  })
  public ResponseEntity<Void> excluir(@PathVariable UUID id) {
    vendaService.excluir(id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/confirmacao")
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Confirmar venda, atribuir número e gerar contas a receber.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Venda confirmada.",
        content =
            @Content(
                schema = @Schema(implementation = VendaResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            "{\"numero\":1,\"status\":\"CONFIRMADA\",\"total\":\"300.00\",\"contasReceber\":[{\"parcela\":1,\"totalParcelas\":3,\"valor\":\"100.00\",\"vencimento\":\"2027-01-10\"}]}"))),
    @ApiResponse(responseCode = "400", description = "Parcelas ou vencimento inválidos."),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão."),
    @ApiResponse(responseCode = "404", description = "Venda inexistente."),
    @ApiResponse(responseCode = "409", description = "Versão desatualizada."),
    @ApiResponse(responseCode = "422", description = "Regra de negócio violada.")
  })
  public VendaResponse confirmar(
      @PathVariable UUID id,
      @Valid @RequestBody ConfirmacaoVendaRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return vendaService.confirmar(id, request, UUID.fromString(jwt.getSubject()));
  }

  @PostMapping("/{id}/cancelamento")
  @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR_COMERCIAL')")
  @Operation(summary = "Cancelar venda confirmada preservando o histórico.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Venda cancelada.",
        content =
            @Content(
                schema = @Schema(implementation = VendaResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            "{\"status\":\"CANCELADA\",\"motivoCancelamento\":\"Cliente desistiu da compra\"}"))),
    @ApiResponse(responseCode = "400", description = "Motivo inválido."),
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão."),
    @ApiResponse(responseCode = "404", description = "Venda inexistente."),
    @ApiResponse(responseCode = "409", description = "Versão desatualizada."),
    @ApiResponse(responseCode = "422", description = "Situação incompatível ou conta paga.")
  })
  public VendaResponse cancelar(
      @PathVariable UUID id,
      @Valid @RequestBody CancelamentoVendaRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return vendaService.cancelar(id, request, UUID.fromString(jwt.getSubject()));
  }
}
