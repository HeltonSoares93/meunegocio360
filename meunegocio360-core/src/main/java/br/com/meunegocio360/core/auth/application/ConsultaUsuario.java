package br.com.meunegocio360.core.auth.application;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface ConsultaUsuario {

  Map<UUID, String> nomesPorIds(Collection<UUID> ids);
}
