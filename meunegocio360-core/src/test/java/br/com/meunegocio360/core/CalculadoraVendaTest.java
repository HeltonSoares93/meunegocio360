package br.com.meunegocio360.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.meunegocio360.core.shared.error.ErroDeNegocio;
import br.com.meunegocio360.core.venda.domain.CalculadoraVenda;
import br.com.meunegocio360.core.venda.domain.ParcelaVenda;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraVendaTest {

  @Test
  void deveArredondarTotalDoItemComHalfUp() {
    BigDecimal total =
        CalculadoraVenda.calcularTotalItem(new BigDecimal("1.500"), new BigDecimal("0.05"));

    assertThat(total).isEqualByComparingTo("0.08");
    assertThat(total.toPlainString()).isEqualTo("0.08");
  }

  @Test
  void deveCalcularTotalDoExemploDaRn04() {
    BigDecimal total =
        CalculadoraVenda.calcularTotalItem(new BigDecimal("2.500"), new BigDecimal("89.90"));

    assertThat(total.toPlainString()).isEqualTo("224.75");
  }

  @Test
  void deveRejeitarTotalDoItemAcimaDoLimite() {
    assertThatThrownBy(
            () ->
                CalculadoraVenda.calcularTotalItem(
                    new BigDecimal("999999.999"), new BigDecimal("9999999999.99")))
        .isInstanceOf(ErroDeNegocio.class)
        .extracting("code")
        .isEqualTo("SALE_TOTAL_LIMIT_EXCEEDED");
  }

  @Test
  void deveRejeitarSomaDaVendaAcimaDoLimite() {
    BigDecimal limite = CalculadoraVenda.LIMITE_TOTAL;

    assertThatThrownBy(() -> CalculadoraVenda.somarTotal(limite, new BigDecimal("0.01")))
        .isInstanceOf(ErroDeNegocio.class)
        .extracting("code")
        .isEqualTo("SALE_TOTAL_LIMIT_EXCEEDED");
  }

  @Test
  void deveDividirParcelasComResiduoNaUltima() {
    List<ParcelaVenda> parcelas =
        CalculadoraVenda.gerarParcelas(new BigDecimal("100.00"), 3, LocalDate.of(2027, 1, 10));

    assertThat(parcelas)
        .extracting(parcela -> parcela.valor().toPlainString())
        .containsExactly("33.33", "33.33", "33.34");
    assertThat(parcelas)
        .extracting(ParcelaVenda::vencimento)
        .containsExactly(
            LocalDate.of(2027, 1, 10), LocalDate.of(2027, 2, 10), LocalDate.of(2027, 3, 10));
  }

  @Test
  void deveGerarParcelasIguaisQuandoDivisaoExata() {
    List<ParcelaVenda> parcelas =
        CalculadoraVenda.gerarParcelas(new BigDecimal("300.00"), 3, LocalDate.of(2027, 1, 10));

    assertThat(parcelas)
        .extracting(parcela -> parcela.valor().toPlainString())
        .containsExactly("100.00", "100.00", "100.00");
    assertThat(parcelas)
        .extracting(ParcelaVenda::vencimento)
        .containsExactly(
            LocalDate.of(2027, 1, 10), LocalDate.of(2027, 2, 10), LocalDate.of(2027, 3, 10));
  }

  @Test
  void deveSeguirLeituraLiteralDosVencimentosMensais() {
    List<ParcelaVenda> parcelas =
        CalculadoraVenda.gerarParcelas(new BigDecimal("100.00"), 3, LocalDate.of(2027, 1, 31));

    assertThat(parcelas)
        .extracting(ParcelaVenda::vencimento)
        .containsExactly(
            LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 28));
  }
}
