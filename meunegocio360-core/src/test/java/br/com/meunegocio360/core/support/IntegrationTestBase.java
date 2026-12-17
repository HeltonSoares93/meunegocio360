package br.com.meunegocio360.core.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

  @DynamicPropertySource
  static void propriedadesDoBanco(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> PostgresTestSupport.container().getJdbcUrl());
    registry.add("spring.datasource.username", () -> PostgresTestSupport.container().getUsername());
    registry.add("spring.datasource.password", () -> PostgresTestSupport.container().getPassword());
    registry.add("JWT_SECRET", () -> "segredo-de-teste-com-mais-de-trinta-e-dois-bytes-1234567890");
    registry.add("CORS_ALLOWED_ORIGINS", () -> "http://localhost:5173");
    registry.add("APP_AUTH_COOKIE_SECURE", () -> "true");
  }
}
