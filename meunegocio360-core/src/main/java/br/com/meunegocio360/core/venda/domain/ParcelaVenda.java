package br.com.meunegocio360.core.venda.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ParcelaVenda(int numero, int totalParcelas, BigDecimal valor, LocalDate vencimento) {}
