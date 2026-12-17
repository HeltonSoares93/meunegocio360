package br.com.meunegocio360.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.meunegocio360.core.support.ContasReceberFake;
import br.com.meunegocio360.core.support.ContasReceberFakeConfig;
import br.com.meunegocio360.core.support.IntegrationTestBase;
import br.com.meunegocio360.core.support.TestUsuariosConfig;
import br.com.meunegocio360.core.venda.api.ConfirmacaoVendaRequest;
import br.com.meunegocio360.core.venda.api.VendaResponse;
import br.com.meunegocio360.core.venda.application.VendaService;
import br.com.meunegocio360.core.venda.domain.ContasReceberDaVenda.DadosGeracao;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestUsuariosConfig.class, ContasReceberFakeConfig.class})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class VendaIntegracaoTest extends IntegrationTestBase {

  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private VendaService vendaService;
  @Autowired private ContasReceberFake contasReceberFake;

  private boolean inicializado;
  private String tokenAdmin;
  private String tokenComercial;
  private String tokenFinanceiro;
  private UUID usuarioAdminId;
  private UUID clienteId;
  private UUID itemMouseId;
  private UUID itemServicoId;

  @BeforeEach
  void prepararDados() throws Exception {
    if (inicializado) {
      return;
    }
    Sessao admin = login(TestUsuariosConfig.ADMIN_EMAIL);
    tokenAdmin = admin.token();
    usuarioAdminId = admin.usuarioId();
    tokenComercial = login(TestUsuariosConfig.COMERCIAL_EMAIL).token();
    tokenFinanceiro = login(TestUsuariosConfig.FINANCEIRO_EMAIL).token();

    MvcResult empresa =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/empresa",
                    tokenAdmin,
                    """
                    {"razaoSocial":"Comércio Exemplo Ltda","cnpj":"11222333000181"}
                    """))
            .andExpect(status().isCreated())
            .andReturn();
    assertThat((Object) JsonPath.read(empresa.getResponse().getContentAsString(), "$.id"))
        .isNotNull();

    MvcResult cliente =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/clientes",
                    tokenComercial,
                    """
                    {
                      "tipoPessoa": "FISICA",
                      "nome": "Maria da Silva",
                      "documento": "529.982.247-25",
                      "email": "maria@exemplo.com.br",
                      "telefone": "11987654321"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();
    clienteId = uuid(cliente, "$.id");

    MvcResult mouse =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/itens-catalogo",
                    tokenComercial,
                    """
                    {
                      "tipo": "PRODUTO",
                      "codigo": "MSE-01",
                      "nome": "Mouse sem fio",
                      "unidade": "UN",
                      "preco": "89.90"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();
    itemMouseId = uuid(mouse, "$.id");

    MvcResult servico =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/itens-catalogo",
                    tokenComercial,
                    """
                    {
                      "tipo": "SERVICO",
                      "codigo": "SRV-001",
                      "nome": "Formatação de notebook",
                      "unidade": "H",
                      "preco": "150.00"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();
    itemServicoId = uuid(servico, "$.id");
    inicializado = true;
  }

  @Test
  void deveCriarEditarListarEExcluirRascunho() throws Exception {
    MvcResult criada =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/vendas",
                    tokenComercial,
                    corpoVenda(
                        "2026-12-15",
                        itens(
                            item(itemMouseId, "2.500", "89.90"),
                            item(itemServicoId, "1", "150.00")))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("RASCUNHO"))
            .andExpect(jsonPath("$.numero").isEmpty())
            .andExpect(jsonPath("$.total").value("374.75"))
            .andExpect(jsonPath("$.itens[0].total").value("224.75"))
            .andExpect(jsonPath("$.itens[1].total").value("150.00"))
            .andReturn();
    UUID vendaId = uuid(criada, "$.id");

    mockMvc
        .perform(
            get("/api/v1/vendas/{id}", vendaId).header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cliente.nome").value("Maria da Silva"))
        .andExpect(jsonPath("$.itens.length()").value(2))
        .andExpect(jsonPath("$.historico.length()").value(0))
        .andExpect(jsonPath("$.contasReceber.length()").value(0));

    mockMvc
        .perform(
            comandoPut(
                "/api/v1/vendas/" + vendaId,
                tokenComercial,
                corpoAtualizacaoVenda(
                    "2026-12-15",
                    itens(item(itemMouseId, "2.500", "89.90"), item(itemServicoId, "1", "150.00")),
                    0)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.versao").value(1))
        .andExpect(jsonPath("$.observacao").value("Venda atualizada"));

    mockMvc
        .perform(
            comandoPut(
                "/api/v1/vendas/" + vendaId,
                tokenComercial,
                corpoAtualizacaoVenda(
                    "2026-12-15",
                    itens(item(itemMouseId, "2.500", "89.90"), item(itemServicoId, "1", "150.00")),
                    0)))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

    mockMvc
        .perform(
            get("/api/v1/vendas")
                .param("q", "MARIA")
                .param("status", "RASCUNHO")
                .param("clienteId", clienteId.toString())
                .param("de", "2026-12-15")
                .param("ate", "2026-12-15")
                .header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id=='" + vendaId + "')]").exists());

    mockMvc
        .perform(
            get("/api/v1/vendas")
                .param("de", "2026-12-16")
                .param("ate", "2026-12-15")
                .header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors[0].field").value("de"));

    mockMvc
        .perform(
            delete("/api/v1/vendas/{id}", vendaId).header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(
            get("/api/v1/vendas/{id}", vendaId).header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("SALE_NOT_FOUND"));
  }

  @Test
  void deveConfirmarComParcelasCancelarEProtegerVendaConfirmada() throws Exception {
    UUID venda300 = criarRascunho("2026-12-15", itens(item(itemServicoId, "1", "300.00")));

    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + venda300 + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":3,"primeiroVencimento":"2027-01-10"}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CONFIRMADA"))
        .andExpect(jsonPath("$.numero").isNumber())
        .andExpect(jsonPath("$.confirmadaPor.nome").value("Operador Comercial Teste"))
        .andExpect(jsonPath("$.historico[0].acao").value("VENDA_CONFIRMADA"))
        .andExpect(jsonPath("$.contasReceber.length()").value(3))
        .andExpect(jsonPath("$.contasReceber[0].valor").value("100.00"))
        .andExpect(jsonPath("$.contasReceber[0].vencimento").value("2027-01-10"))
        .andExpect(jsonPath("$.contasReceber[1].vencimento").value("2027-02-10"))
        .andExpect(jsonPath("$.contasReceber[2].vencimento").value("2027-03-10"));

    DadosGeracao geracao300 =
        contasReceberFake.geracoes().stream()
            .filter(geracao -> geracao.vendaId().equals(venda300))
            .findFirst()
            .orElseThrow();
    assertThat(geracao300.parcelas())
        .extracting(parcela -> parcela.valor().toPlainString())
        .containsExactly("100.00", "100.00", "100.00");

    mockMvc
        .perform(
            comandoPut(
                "/api/v1/vendas/" + venda300,
                tokenComercial,
                corpoAtualizacaoVenda("2026-12-15", itens(item(itemServicoId, "1", "300.00")), 1)))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SALE_INVALID_STATUS"));

    mockMvc
        .perform(
            delete("/api/v1/vendas/{id}", venda300).header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SALE_INVALID_STATUS"));

    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + venda300 + "/confirmacao",
                tokenComercial,
                """
                {"versao":1,"parcelas":1}
                """))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SALE_INVALID_STATUS"));

    UUID venda100 = criarRascunho("2026-12-15", itens(item(itemMouseId, "1", "100.00")));
    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + venda100 + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":3,"primeiroVencimento":"2027-01-31"}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.contasReceber[0].valor").value("33.33"))
        .andExpect(jsonPath("$.contasReceber[1].valor").value("33.33"))
        .andExpect(jsonPath("$.contasReceber[2].valor").value("33.34"))
        .andExpect(jsonPath("$.contasReceber[0].vencimento").value("2027-01-31"))
        .andExpect(jsonPath("$.contasReceber[1].vencimento").value("2027-02-28"))
        .andExpect(jsonPath("$.contasReceber[2].vencimento").value("2027-03-28"));

    MvcResult cancelada =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/vendas/" + venda300 + "/cancelamento",
                    tokenComercial,
                    """
                    {"versao":1,"motivo":"Cliente desistiu da compra"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADA"))
            .andExpect(jsonPath("$.motivoCancelamento").value("Cliente desistiu da compra"))
            .andExpect(jsonPath("$.canceladaPor.nome").value("Operador Comercial Teste"))
            .andExpect(jsonPath("$.historico.length()").value(2))
            .andExpect(jsonPath("$.historico[1].acao").value("VENDA_CANCELADA"))
            .andReturn();
    assertThat(
            contasReceberFake.cancelamentos().stream()
                .anyMatch(cancelamento -> cancelamento.vendaId().equals(venda300)))
        .isTrue();

    Integer numeroCancelada =
        JsonPath.read(cancelada.getResponse().getContentAsString(), "$.numero");
    mockMvc
        .perform(
            get("/api/v1/vendas/{id}", venda300).header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELADA"))
        .andExpect(jsonPath("$.itens.length()").value(1));

    mockMvc
        .perform(
            get("/api/v1/vendas")
                .param("status", "CANCELADA")
                .param("q", String.valueOf(numeroCancelada))
                .header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id=='" + venda300 + "')]").exists());

    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + venda300 + "/cancelamento",
                tokenComercial,
                """
                {"versao":2,"motivo":"Tentativa repetida"}
                """))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SALE_INVALID_STATUS"));
  }

  @Test
  void deveValidarErrosDeNegocioCamposEPerfilFinanceiro() throws Exception {
    UUID inexistente = UUID.randomUUID();
    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas",
                tokenComercial,
                corpoVenda(
                    "2026-12-15",
                    itens(item(itemMouseId, "1", "89.90"), item(inexistente, "1", "10.00")))))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.code").value("ITEM_INVALID"))
        .andExpect(jsonPath("$.errors[0].field").value("itens[1].itemCatalogoId"));

    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas",
                tokenComercial,
                corpoVenda("2026-12-15", itens(item(itemMouseId, "1.2345", "89.90")))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.errors[0].field").value("itens[0].quantidade"));

    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas",
                tokenComercial,
                corpoVenda("2026-12-15", itens(item(itemMouseId, "1", "-1.00")))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("itens[0].precoUnitario"));

    UUID semItens = criarRascunho("2026-12-15", "[]");
    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + semItens + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":1}
                """))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SALE_WITHOUT_ITEMS"));

    UUID totalZero = criarRascunho("2026-12-15", itens(item(itemMouseId, "1", "0.00")));
    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + totalZero + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":1}
                """))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SALE_TOTAL_ZERO"));

    UUID paraValidarParcelas = criarRascunho("2026-12-15", itens(item(itemMouseId, "1", "89.90")));
    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + paraValidarParcelas + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":13}
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("parcelas"));
    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + paraValidarParcelas + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":1,"primeiroVencimento":"2026-12-14"}
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("primeiroVencimento"));

    mockMvc
        .perform(get("/api/v1/vendas").header("Authorization", bearer(tokenFinanceiro)))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
  }

  @Test
  void devePreservarSnapshotQuandoCatalogoMudaEItemEhInativado() throws Exception {
    MvcResult itemCriado =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/itens-catalogo",
                    tokenComercial,
                    """
                    {
                      "tipo": "PRODUTO",
                      "codigo": "TEC-01",
                      "nome": "Teclado mecânico",
                      "unidade": "UN",
                      "preco": "10.00"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();
    UUID itemId = uuid(itemCriado, "$.id");

    UUID vendaId = criarRascunho("2026-12-15", itens(itemSemPreco(itemId, "1")));
    mockMvc
        .perform(
            comandoPut(
                "/api/v1/itens-catalogo/" + itemId,
                tokenComercial,
                """
                {
                  "tipo": "PRODUTO",
                  "codigo": "TEC-01",
                  "nome": "Teclado mecânico atualizado",
                  "unidade": "UN",
                  "preco": "20.00",
                  "versao": 0
                }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.versao").value(1));
    mockMvc
        .perform(
            comandoPatch(
                "/api/v1/itens-catalogo/" + itemId + "/situacao",
                tokenComercial,
                """
                {"ativo":false,"versao":1}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ativo").value(false));

    mockMvc
        .perform(
            get("/api/v1/vendas/{id}", vendaId).header("Authorization", bearer(tokenComercial)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.itens[0].nome").value("Teclado mecânico"))
        .andExpect(jsonPath("$.itens[0].precoUnitario").value("10.00"))
        .andExpect(jsonPath("$.total").value("10.00"));

    mockMvc
        .perform(
            comandoPost(
                "/api/v1/vendas/" + vendaId + "/confirmacao",
                tokenComercial,
                """
                {"versao":0,"parcelas":1}
                """))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("ITEM_INVALID"))
        .andExpect(jsonPath("$.errors[0].field").value("itens[0].itemCatalogoId"));
  }

  @Test
  void deveNumerarAtomicamenteEAuditarAppendOnly() throws Exception {
    UUID vendaA = criarRascunho("2026-12-15", itens(item(itemServicoId, "1", "50.00")));
    UUID vendaB = criarRascunho("2026-12-15", itens(item(itemServicoId, "1", "50.00")));
    CountDownLatch inicio = new CountDownLatch(1);
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      Future<VendaResponse> futureA =
          executor.submit(
              () -> {
                inicio.await(5, TimeUnit.SECONDS);
                return vendaService.confirmar(
                    vendaA,
                    new ConfirmacaoVendaRequest(0L, 1, LocalDate.of(2026, 12, 15)),
                    usuarioAdminId);
              });
      Future<VendaResponse> futureB =
          executor.submit(
              () -> {
                inicio.await(5, TimeUnit.SECONDS);
                return vendaService.confirmar(
                    vendaB,
                    new ConfirmacaoVendaRequest(0L, 1, LocalDate.of(2026, 12, 15)),
                    usuarioAdminId);
              });
      inicio.countDown();
      VendaResponse respostaA = futureA.get(15, TimeUnit.SECONDS);
      VendaResponse respostaB = futureB.get(15, TimeUnit.SECONDS);

      assertThat(respostaA.numero()).isNotNull();
      assertThat(respostaB.numero()).isNotNull();
      assertThat(respostaA.numero()).isNotEqualTo(respostaB.numero());
      assertThat(Math.abs(respostaA.numero() - respostaB.numero())).isEqualTo(1);
    } finally {
      executor.shutdownNow();
    }

    UUID auditoriaId =
        jdbcTemplate.queryForObject(
            "select id from registro_auditoria where entidade_id = ?::uuid",
            UUID.class,
            vendaA.toString());
    assertThat(auditoriaId).isNotNull();
    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "update registro_auditoria set acao = 'ALTERADA' where id = ?", auditoriaId))
        .isInstanceOf(DataAccessException.class);
    assertThatThrownBy(
            () -> jdbcTemplate.update("delete from registro_auditoria where id = ?", auditoriaId))
        .isInstanceOf(DataAccessException.class);
  }

  private Sessao login(String email) throws Exception {
    MvcResult resultado =
        mockMvc
            .perform(
                comandoPost(
                    "/api/v1/auth/login",
                    null,
                    """
                    {"email":"%s","senha":"%s"}
                    """
                        .formatted(email, TestUsuariosConfig.SENHA)))
            .andExpect(status().isOk())
            .andReturn();
    String corpo = resultado.getResponse().getContentAsString();
    return new Sessao(
        JsonPath.read(corpo, "$.accessToken"),
        UUID.fromString(JsonPath.read(corpo, "$.usuario.id")));
  }

  private UUID criarRascunho(String dataVenda, String itensJson) throws Exception {
    MvcResult resultado =
        mockMvc
            .perform(
                comandoPost("/api/v1/vendas", tokenComercial, corpoVenda(dataVenda, itensJson)))
            .andExpect(status().isCreated())
            .andReturn();
    return uuid(resultado, "$.id");
  }

  private static MockHttpServletRequestBuilder comandoPost(
      String caminho, String token, String corpo) {
    MockHttpServletRequestBuilder builder =
        post(caminho).contentType(MediaType.APPLICATION_JSON).content(corpo);
    if (token != null) {
      builder.header("Authorization", bearer(token));
    }
    return builder;
  }

  private static MockHttpServletRequestBuilder comandoPut(
      String caminho, String token, String corpo) {
    return put(caminho)
        .header("Authorization", bearer(token))
        .contentType(MediaType.APPLICATION_JSON)
        .content(corpo);
  }

  private static MockHttpServletRequestBuilder comandoPatch(
      String caminho, String token, String corpo) {
    return patch(caminho)
        .header("Authorization", bearer(token))
        .contentType(MediaType.APPLICATION_JSON)
        .content(corpo);
  }

  private static String bearer(String token) {
    return "Bearer " + token;
  }

  private String corpoVenda(String dataVenda, String itensJson) {
    return """
        {
          "clienteId": "%s",
          "dataVenda": "%s",
          "observacao": "Venda de teste",
          "itens": %s
        }
        """
        .formatted(clienteId, dataVenda, itensJson);
  }

  private String corpoAtualizacaoVenda(String dataVenda, String itensJson, long versao) {
    return """
        {
          "clienteId": "%s",
          "dataVenda": "%s",
          "observacao": "Venda atualizada",
          "itens": %s,
          "versao": %d
        }
        """
        .formatted(clienteId, dataVenda, itensJson, versao);
  }

  private static String itens(String... itens) {
    return "[" + String.join(",", itens) + "]";
  }

  private static String item(UUID itemCatalogoId, String quantidade, String precoUnitario) {
    return """
        {
          "itemCatalogoId": "%s",
          "quantidade": "%s",
          "precoUnitario": "%s"
        }
        """
        .formatted(itemCatalogoId, quantidade, precoUnitario);
  }

  private static String itemSemPreco(UUID itemCatalogoId, String quantidade) {
    return """
        {
          "itemCatalogoId": "%s",
          "quantidade": "%s"
        }
        """
        .formatted(itemCatalogoId, quantidade);
  }

  private static UUID uuid(MvcResult resultado, String caminho) throws Exception {
    return UUID.fromString(JsonPath.read(resultado.getResponse().getContentAsString(), caminho));
  }

  private record Sessao(String token, UUID usuarioId) {}
}
