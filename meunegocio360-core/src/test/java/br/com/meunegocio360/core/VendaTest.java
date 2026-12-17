package br.com.meunegocio360.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.meunegocio360.core.shared.error.ErroDeNegocio;
import br.com.meunegocio360.core.venda.domain.ItemVenda;
import br.com.meunegocio360.core.venda.domain.StatusVenda;
import br.com.meunegocio360.core.venda.domain.Venda;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VendaTest {

  private static final Instant AGORA = Instant.parse("2026-12-15T12:00:00Z");
  private static final UUID EMPRESA_ID = UUID.randomUUID();
  private static final UUID CLIENTE_ID = UUID.randomUUID();
  private static final UUID USUARIO_ID = UUID.randomUUID();
  private static final UUID ITEM_CATALOGO_ID = UUID.randomUUID();

  @Test
  void deveIniciarComoRascunhoESerConfirmadaUmaUnicaVez() {
    Venda venda = novaVenda();
    assertThat(venda.getStatus()).isEqualTo(StatusVenda.RASCUNHO);
    assertThat(venda.getNumero()).isNull();

    venda.confirmar(10, USUARIO_ID, AGORA);

    assertThat(venda.getStatus()).isEqualTo(StatusVenda.CONFIRMADA);
    assertThat(venda.getNumero()).isEqualTo(10);
    assertThat(venda.getConfirmadaEm()).isEqualTo(AGORA);
    assertThat(venda.getConfirmadaPor()).isEqualTo(USUARIO_ID);

    assertThatThrownBy(() -> venda.confirmar(11, USUARIO_ID, AGORA))
        .isInstanceOf(ErroDeNegocio.class)
        .extracting("code")
        .isEqualTo("SALE_INVALID_STATUS");
  }

  @Test
  void deveCancelarSomenteVendaConfirmadaEPreservarItens() {
    Venda venda = novaVenda();
    assertThatThrownBy(() -> venda.cancelar(USUARIO_ID, "Cliente desistiu", AGORA))
        .isInstanceOf(ErroDeNegocio.class)
        .extracting("code")
        .isEqualTo("SALE_INVALID_STATUS");

    venda.confirmar(1, USUARIO_ID, AGORA);
    venda.cancelar(USUARIO_ID, "Cliente desistiu", AGORA);

    assertThat(venda.getStatus()).isEqualTo(StatusVenda.CANCELADA);
    assertThat(venda.getMotivoCancelamento()).isEqualTo("Cliente desistiu");
    assertThat(venda.getCanceladaEm()).isEqualTo(AGORA);
    assertThat(venda.getCanceladaPor()).isEqualTo(USUARIO_ID);
    assertThat(venda.getItens()).hasSize(1);

    assertThatThrownBy(() -> venda.cancelar(USUARIO_ID, "Outro motivo", AGORA))
        .isInstanceOf(ErroDeNegocio.class)
        .extracting("code")
        .isEqualTo("SALE_INVALID_STATUS");
  }

  @Test
  void naoDeveEditarVendaConfirmada() {
    Venda venda = novaVenda();
    venda.confirmar(1, USUARIO_ID, AGORA);

    assertThatThrownBy(
            () ->
                venda.atualizarRascunho(
                    CLIENTE_ID,
                    LocalDate.of(2026, 12, 16),
                    null,
                    List.of(novoItem(venda)),
                    new BigDecimal("100.00"),
                    AGORA))
        .isInstanceOf(ErroDeNegocio.class)
        .extracting("code")
        .isEqualTo("SALE_INVALID_STATUS");
  }

  private static Venda novaVenda() {
    Venda venda = new Venda(EMPRESA_ID, CLIENTE_ID, LocalDate.of(2026, 12, 15), null, AGORA);
    ItemVenda item = novoItem(venda);
    venda.atualizarRascunho(
        CLIENTE_ID,
        LocalDate.of(2026, 12, 15),
        "Observação",
        List.of(item),
        new BigDecimal("100.00"),
        AGORA);
    return venda;
  }

  private static ItemVenda novoItem(Venda venda) {
    return new ItemVenda(
        venda.getEmpresaId(),
        ITEM_CATALOGO_ID,
        0,
        "ITEM-01",
        "Item de teste",
        "PRODUTO",
        "UN",
        new BigDecimal("1.000"),
        new BigDecimal("100.00"),
        new BigDecimal("100.00"),
        AGORA);
  }
}
