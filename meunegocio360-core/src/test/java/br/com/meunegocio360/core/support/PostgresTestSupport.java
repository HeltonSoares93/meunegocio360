package br.com.meunegocio360.core.support;

import org.testcontainers.containers.PostgreSQLContainer;

public final class PostgresTestSupport {

  private static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:17")
          .withDatabaseName("meunegocio360_test")
          .withUsername("meunegocio360")
          .withPassword("meunegocio360");

  static {
    POSTGRES.start();
  }

  private PostgresTestSupport() {}

  public static PostgreSQLContainer<?> container() {
    return POSTGRES;
  }
}
