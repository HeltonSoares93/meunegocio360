package br.com.meunegocio360.core.support;

import br.com.meunegocio360.core.auth.domain.CredencialService;
import br.com.meunegocio360.core.auth.domain.Perfil;
import br.com.meunegocio360.core.auth.domain.Usuario;
import br.com.meunegocio360.core.auth.domain.UsuarioRepositorio;
import java.time.Clock;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class TestUsuariosConfig {

  public static final String SENHA = "senha-teste-123";
  public static final String ADMIN_EMAIL = "admin@teste.local";
  public static final String COMERCIAL_EMAIL = "comercial@teste.local";
  public static final String FINANCEIRO_EMAIL = "financeiro@teste.local";

  @Bean
  ApplicationRunner seedUsuariosTeste(
      UsuarioRepositorio usuarioRepositorio, CredencialService credencialService, Clock clock) {
    return arguments -> {
      criarSeAusente(
          usuarioRepositorio,
          credencialService,
          clock,
          "Administrador Teste",
          ADMIN_EMAIL,
          Perfil.ADMIN);
      criarSeAusente(
          usuarioRepositorio,
          credencialService,
          clock,
          "Operador Comercial Teste",
          COMERCIAL_EMAIL,
          Perfil.OPERADOR_COMERCIAL);
      criarSeAusente(
          usuarioRepositorio,
          credencialService,
          clock,
          "Operador Financeiro Teste",
          FINANCEIRO_EMAIL,
          Perfil.OPERADOR_FINANCEIRO);
    };
  }

  private static void criarSeAusente(
      UsuarioRepositorio usuarioRepositorio,
      CredencialService credencialService,
      Clock clock,
      String nome,
      String email,
      Perfil perfil) {
    if (!usuarioRepositorio.existePorEmail(email)) {
      usuarioRepositorio.salvar(
          new Usuario(nome, email, credencialService.codificar(SENHA), perfil, clock.instant()));
    }
  }
}
