package br.com.meunegocio360.core.shared.auditoria;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Immutable
@Table(name = "registro_auditoria")
public class RegistroAuditoria {

  @Id
  @UuidGenerator
  @Column(name = "id")
  private UUID id;

  @Column(name = "empresa_id", nullable = false)
  private UUID empresaId;

  @Column(nullable = false, length = 30)
  private String entidade;

  @Column(name = "entidade_id", nullable = false)
  private UUID entidadeId;

  @Column(nullable = false, length = 40)
  private String acao;

  @Column(name = "usuario_id", nullable = false)
  private UUID usuarioId;

  @Column(name = "ocorrido_em", nullable = false)
  private Instant ocorridoEm;

  @Column(length = 300)
  private String detalhe;

  protected RegistroAuditoria() {}

  public RegistroAuditoria(
      UUID empresaId,
      String entidade,
      UUID entidadeId,
      String acao,
      UUID usuarioId,
      Instant ocorridoEm,
      String detalhe) {
    this.empresaId = empresaId;
    this.entidade = entidade;
    this.entidadeId = entidadeId;
    this.acao = acao;
    this.usuarioId = usuarioId;
    this.ocorridoEm = ocorridoEm;
    this.detalhe = detalhe;
  }

  public UUID getId() {
    return id;
  }

  public UUID getEmpresaId() {
    return empresaId;
  }

  public String getEntidade() {
    return entidade;
  }

  public UUID getEntidadeId() {
    return entidadeId;
  }

  public String getAcao() {
    return acao;
  }

  public UUID getUsuarioId() {
    return usuarioId;
  }

  public Instant getOcorridoEm() {
    return ocorridoEm;
  }

  public String getDetalhe() {
    return detalhe;
  }
}
