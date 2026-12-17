package br.com.meunegocio360.core.venda.domain;

import br.com.meunegocio360.core.shared.error.ErroDeNegocio;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "venda")
public class Venda {

  @Id
  @UuidGenerator
  @Column(name = "id")
  private UUID id;

  @Column(name = "empresa_id", nullable = false)
  private UUID empresaId;

  @Column(name = "cliente_id", nullable = false)
  private UUID clienteId;

  @Column(nullable = true)
  private Integer numero;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private StatusVenda status;

  @Column(name = "data_venda", nullable = false)
  private LocalDate dataVenda;

  @Column(length = 500)
  private String observacao;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);

  @Column(name = "confirmada_em")
  private Instant confirmadaEm;

  @Column(name = "confirmada_por")
  private UUID confirmadaPor;

  @Column(name = "cancelada_em")
  private Instant canceladaEm;

  @Column(name = "cancelada_por")
  private UUID canceladaPor;

  @Column(name = "motivo_cancelamento", length = 300)
  private String motivoCancelamento;

  @Column(name = "criado_em", nullable = false)
  private Instant criadoEm;

  @Column(name = "atualizado_em", nullable = false)
  private Instant atualizadoEm;

  @Version
  @Column(nullable = false)
  private long versao;

  @OneToMany(
      mappedBy = "venda",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  @OrderBy("ordem ASC")
  private List<ItemVenda> itens = new ArrayList<>();

  protected Venda() {}

  public Venda(
      UUID empresaId, UUID clienteId, LocalDate dataVenda, String observacao, Instant agora) {
    this.empresaId = empresaId;
    this.clienteId = clienteId;
    this.status = StatusVenda.RASCUNHO;
    this.dataVenda = dataVenda;
    this.observacao = observacao;
    this.criadoEm = agora;
    this.atualizadoEm = agora;
  }

  public void atualizarRascunho(
      UUID clienteId,
      LocalDate dataVenda,
      String observacao,
      List<ItemVenda> novosItens,
      BigDecimal total,
      Instant agora) {
    validarRascunho();
    this.clienteId = clienteId;
    this.dataVenda = dataVenda;
    this.observacao = observacao;
    this.total = total;
    substituirItens(novosItens);
    this.atualizadoEm = agora;
  }

  public void confirmar(int numero, UUID usuarioId, Instant agora) {
    validarRascunho();
    this.status = StatusVenda.CONFIRMADA;
    this.numero = numero;
    this.confirmadaEm = agora;
    this.confirmadaPor = usuarioId;
    this.atualizadoEm = agora;
  }

  public void cancelar(UUID usuarioId, String motivo, Instant agora) {
    if (this.status != StatusVenda.CONFIRMADA) {
      throw statusInvalido();
    }
    this.status = StatusVenda.CANCELADA;
    this.canceladaEm = agora;
    this.canceladaPor = usuarioId;
    this.motivoCancelamento = motivo;
    this.atualizadoEm = agora;
  }

  public void validarRascunho() {
    if (this.status != StatusVenda.RASCUNHO) {
      throw statusInvalido();
    }
  }

  private void substituirItens(List<ItemVenda> novosItens) {
    this.itens.clear();
    novosItens.forEach(this::adicionarItem);
  }

  private void adicionarItem(ItemVenda item) {
    item.vincularVenda(this);
    this.itens.add(item);
  }

  private static ErroDeNegocio statusInvalido() {
    return new ErroDeNegocio(
        422,
        "SALE_INVALID_STATUS",
        "Situação da venda incompatível",
        "A operação não é permitida para a situação atual da venda.");
  }

  public UUID getId() {
    return id;
  }

  public UUID getEmpresaId() {
    return empresaId;
  }

  public UUID getClienteId() {
    return clienteId;
  }

  public Integer getNumero() {
    return numero;
  }

  public StatusVenda getStatus() {
    return status;
  }

  public LocalDate getDataVenda() {
    return dataVenda;
  }

  public String getObservacao() {
    return observacao;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public Instant getConfirmadaEm() {
    return confirmadaEm;
  }

  public UUID getConfirmadaPor() {
    return confirmadaPor;
  }

  public Instant getCanceladaEm() {
    return canceladaEm;
  }

  public UUID getCanceladaPor() {
    return canceladaPor;
  }

  public String getMotivoCancelamento() {
    return motivoCancelamento;
  }

  public Instant getCriadoEm() {
    return criadoEm;
  }

  public Instant getAtualizadoEm() {
    return atualizadoEm;
  }

  public long getVersao() {
    return versao;
  }

  public List<ItemVenda> getItens() {
    return Collections.unmodifiableList(itens);
  }
}
