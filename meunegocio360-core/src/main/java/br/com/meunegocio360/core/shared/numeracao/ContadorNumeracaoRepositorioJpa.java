package br.com.meunegocio360.core.shared.numeracao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.UUID;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.stereotype.Repository;

@Repository
public class ContadorNumeracaoRepositorioJpa implements ContadorNumeracaoRepositorio {

  private static final String SQL_INCREMENTO =
      """
      INSERT INTO contador_numeracao (empresa_id, tipo, ultimo_numero)
      VALUES (?, ?, 1)
      ON CONFLICT (empresa_id, tipo)
      DO UPDATE SET ultimo_numero = contador_numeracao.ultimo_numero + 1
      RETURNING ultimo_numero
      """;

  private final EntityManager entityManager;

  public ContadorNumeracaoRepositorioJpa(EntityManagerFactory entityManagerFactory) {
    this.entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
  }

  @Override
  public int proximoNumero(UUID empresaId, String tipo) {
    Number numero =
        (Number)
            entityManager
                .createNativeQuery(SQL_INCREMENTO)
                .setParameter(1, empresaId)
                .setParameter(2, tipo)
                .getSingleResult();
    if (numero == null) {
      throw new IllegalStateException("Não foi possível incrementar o contador de numeração.");
    }
    return numero.intValue();
  }
}
