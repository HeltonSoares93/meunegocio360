package br.com.meunegocio360.core.shared.numeracao;

import java.util.UUID;

public interface ContadorNumeracaoRepositorio {

  int proximoNumero(UUID empresaId, String tipo);
}
