package br.com.meunegocio360.core.venda.domain;

import br.com.meunegocio360.core.shared.error.ErroDeNegocio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CalculadoraVenda {

  public static final BigDecimal LIMITE_TOTAL = new BigDecimal("9999999999.99");
  public static final BigDecimal QUANTIDADE_MAXIMA = new BigDecimal("999999.999");
  public static final BigDecimal PRECO_MAXIMO = new BigDecimal("9999999999.99");

  private CalculadoraVenda() {}

  public static BigDecimal calcularTotalItem(BigDecimal quantidade, BigDecimal precoUnitario) {
    BigDecimal total = quantidade.multiply(precoUnitario).setScale(2, RoundingMode.HALF_UP);
    if (total.compareTo(LIMITE_TOTAL) > 0) {
      throw limiteExcedido();
    }
    return total;
  }

  public static BigDecimal somarTotal(BigDecimal totalAtual, BigDecimal totalItem) {
    BigDecimal total = totalAtual.add(totalItem).setScale(2, RoundingMode.HALF_UP);
    if (total.compareTo(LIMITE_TOTAL) > 0) {
      throw limiteExcedido();
    }
    return total;
  }

  public static List<ParcelaVenda> gerarParcelas(
      BigDecimal total, int parcelas, LocalDate primeiroVencimento) {
    BigDecimal valorBase = total.divide(BigDecimal.valueOf(parcelas), 2, RoundingMode.DOWN);
    BigDecimal valorTa = valorBase.multiply(BigDecimal.valueOf(parcelas - 1));
    BigDecimal ultimaParcela = total.subtract(valorTa).setScale(2, RoundingMode.UNNECESSARY);

    List<ParcelaVenda> resultado = new ArrayList<>();
    LocalDate vencimento = primeiroVencimento;
    for (int numero = 1; numero <= parcelas; numero++) {
      BigDecimal valor = numero == parcelas ? ultimaParcela : valorBase;
      resultado.add(new ParcelaVenda(numero, parcelas, valor, vencimento));
      vencimento = vencimento.plusMonths(1);
    }
    return resultado;
  }

  private static ErroDeNegocio limiteExcedido() {
    return new ErroDeNegocio(
        422,
        "SALE_TOTAL_LIMIT_EXCEEDED",
        "Limite de valor excedido",
        "O total do item ou da venda excede o limite permitido.");
  }
}
