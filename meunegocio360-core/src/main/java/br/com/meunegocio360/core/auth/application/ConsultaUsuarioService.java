package br.com.meunegocio360.core.auth.application;

import br.com.meunegocio360.core.auth.domain.UsuarioRepositorio;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaUsuarioService implements ConsultaUsuario {

  private final UsuarioRepositorio usuarioRepositorio;

  public ConsultaUsuarioService(UsuarioRepositorio usuarioRepositorio) {
    this.usuarioRepositorio = usuarioRepositorio;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<UUID, String> nomesPorIds(Collection<UUID> ids) {
    Map<UUID, String> resultado = new LinkedHashMap<>();
    ids.stream()
        .distinct()
        .forEach(
            id ->
                usuarioRepositorio
                    .buscarPorId(id)
                    .ifPresent(usuario -> resultado.put(id, usuario.getNome())));
    return resultado;
  }
}
