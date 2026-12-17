package br.com.meunegocio360.core.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class ContasReceberFakeConfig {

  @Bean
  ContasReceberFake contasReceberFake() {
    return new ContasReceberFake();
  }
}
