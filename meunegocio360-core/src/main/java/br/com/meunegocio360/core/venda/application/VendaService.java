package br.com.meunegocio360.core.venda.application;

import br.com.meunegocio360.core.auth.application.ConsultaUsuario;
import br.com.meunegocio360.core.catalogo.application.ConsultaItemCatalogo;
import br.com.meunegocio360.core.catalogo.application.ConsultaItemCatalogo.ItemResumo;
import br.com.meunegocio360.core.cliente.application.ConsultaCliente;
import br.com.meunegocio360.core.cliente.application.ConsultaCliente.ClienteResumo;
import br.com.meunegocio360.core.empresa.application.EmpresaAtiva;
import br.com.meunegocio360.core.empresa.application.EmpresaAtiva.Contexto;
import br.com.meunegocio360.core.shared.auditoria.AuditoriaService;
import br.com.meunegocio360.core.shared.auditoria.AuditoriaService.RegistroAuditoriaResumo;
import br.com.meunegocio360.core.shared.error.ErroDeNegocio;
import br.com.meunegocio360.core.shared.error.ProblemResponse.FieldValidationError;
import br.com.meunegocio360.core.shared.numeracao.ContadorNumeracaoRepositorio;
import br.com.meunegocio360.core.venda.api.AtualizarVendaRequest;
import br.com.meunegocio360.core.venda.api.CancelamentoVendaRequest;
import br.com.meunegocio360.core.venda.api.ConfirmacaoVendaRequest;
import br.com.meunegocio360.core.venda.api.ContaReceberVendaResponse;
import br.com.meunegocio360.core.venda.api.HistoricoVendaResponse;
import br.com.meunegocio360.core.venda.api.ItemVendaRequest;
import br.com.meunegocio360.core.venda.api.ItemVendaResponse;
import br.com.meunegocio360.core.venda.api.PaginaVendasResponse;
import br.com.meunegocio360.core.venda.api.UsuarioResumoResponse;
import br.com.meunegocio360.core.venda.api.VendaClienteResponse;
import br.com.meunegocio360.core.venda.api.VendaRequest;
import br.com.meunegocio360.core.venda.api.VendaResponse;
import br.com.meunegocio360.core.venda.domain.CalculadoraVenda;
import br.com.meunegocio360.core.venda.domain.ContasReceberDaVenda;
import br.com.meunegocio360.core.venda.domain.ContasReceberDaVenda.ContaReceberResumo;
import br.com.meunegocio360.core.venda.domain.ContasReceberDaVenda.DadosCancelamento;
import br.com.meunegocio360.core.venda.domain.ContasReceberDaVenda.DadosGeracao;
import br.com.meunegocio360.core.venda.domain.FiltroStatusVenda;
import br.com.meunegocio360.core.venda.domain.ItemVenda;
import br.com.meunegocio360.core.venda.domain.PaginaVendas;
import br.com.meunegocio360.core.venda.domain.ParcelaVenda;
import br.com.meunegocio360.core.venda.domain.StatusVenda;
import br.com.meunegocio360.core.venda.domain.Venda;
import br.com.meunegocio360.core.venda.domain.VendaRepositorio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VendaService {

  private static final String ENTIDADE_AUDITORIA = "VENDA";
  private static final String ACAO_CONFIRMACAO = "VENDA_CONFIRMADA";
  private static final String ACAO_CANCELAMENTO = "VENDA_CANCELADA";
  private static final String TIPO_NUMERACAO = "VENDA";
  private static final Set<String> CAMPOS_ORDENACAO =
      Set.of("dataVenda", "numero", "total", "criadoEm");
  private static final Pattern QUANTIDADE_PATTERN = Pattern.compile("^\\d{1,6}(\\.\\d{1,3})?$");
  private static final Pattern PRECO_PATTERN = Pattern.compile("^\\d{1,10}(\\.\\d{1,2})?$");
  private static final Pattern NUMERO_PATTERN = Pattern.compile("^\\d{1,10}$");

  private final VendaRepositorio vendaRepositorio;
  private final EmpresaAtiva empresaAtiva;
  private final ConsultaCliente consultaCliente;
  private final ConsultaItemCatalogo consultaItemCatalogo;
  private final ConsultaUsuario consultaUsuario;
  private final AuditoriaService auditoriaService;
  private final ContadorNumeracaoRepositorio contadorNumeracaoRepositorio;
  private final List<ContasReceberDaVenda> contasReceberDaVenda;
  private final Clock clock;

  public VendaService(
      VendaRepositorio vendaRepositorio,
      EmpresaAtiva empresaAtiva,
      ConsultaCliente consultaCliente,
      ConsultaItemCatalogo consultaItemCatalogo,
      ConsultaUsuario consultaUsuario,
      AuditoriaService auditoriaService,
      ContadorNumeracaoRepositorio contadorNumeracaoRepositorio,
      List<ContasReceberDaVenda> contasReceberDaVenda,
      Clock clock) {
    this.vendaRepositorio = vendaRepositorio;
    this.empresaAtiva = empresaAtiva;
    this.consultaCliente = consultaCliente;
    this.consultaItemCatalogo = consultaItemCatalogo;
    this.consultaUsuario = consultaUsuario;
    this.auditoriaService = auditoriaService;
    this.contadorNumeracaoRepositorio = contadorNumeracaoRepositorio;
    this.contasReceberDaVenda = contasReceberDaVenda;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PaginaVendasResponse listar(
      String q,
      FiltroStatusVenda status,
      UUID clienteId,
      LocalDate de,
      LocalDate ate,
      int page,
      int size,
      String sort) {
    validarPaginacao(page, size);
    String ordenacao = validarOrdenacao(sort);
    if (de != null && ate != null && de.isAfter(ate)) {
      throw validacaoCampo("de", "não pode ser posterior a ate");
    }

    UUID empresaId = empresaAtiva.obterId();
    String busca = normalizarBusca(q);
    Integer numeroExato = parseNumeroBusca(busca);
    List<UUID> clientesPorNome =
        busca == null ? List.of() : consultaCliente.buscarIdsPorNome(empresaId, busca);
    FiltroStatusVenda filtro = status == null ? FiltroStatusVenda.TODAS : status;
    PaginaVendas pagina =
        vendaRepositorio.listar(
            empresaId,
            filtro.statusOuNulo(),
            clienteId,
            de,
            ate,
            busca != null,
            numeroExato,
            clientesPorNome,
            page,
            size,
            ordenacao);
    return new PaginaVendasResponse(
        montarRespostas(pagina.content(), empresaId),
        pagina.page(),
        pagina.size(),
        pagina.totalElements(),
        pagina.totalPages());
  }

  @Transactional
  public VendaResponse cadastrar(VendaRequest request) {
    Contexto contexto = empresaAtiva.obterContexto();
    Instant agora = clock.instant();
    Preparacao preparacao = preparar(contexto.id(), request);
    LocalDate dataVenda = dataVendaOuHoje(request.dataVenda(), contexto.fusoHorario());
    Venda venda =
        new Venda(contexto.id(), request.clienteId(), dataVenda, request.observacao(), agora);
    List<ItemVenda> itens = montarItens(contexto.id(), preparacao.itens(), agora);
    venda.atualizarRascunho(
        request.clienteId(), dataVenda, request.observacao(), itens, preparacao.total(), agora);
    Venda salva = salvar(venda);
    return montarRespostas(List.of(salva), contexto.id()).get(0);
  }

  @Transactional
  public VendaResponse atualizar(UUID id, AtualizarVendaRequest request) {
    Contexto contexto = empresaAtiva.obterContexto();
    Venda venda = buscarVenda(id, contexto.id());
    venda.validarRascunho();
    validarVersao(venda, request.versao());
    Preparacao preparacao = preparar(contexto.id(), request.paraVendaRequest());
    Instant agora = clock.instant();
    LocalDate dataVenda = dataVendaOuHoje(request.dataVenda(), contexto.fusoHorario());
    List<ItemVenda> itens = montarItens(contexto.id(), preparacao.itens(), agora);
    venda.atualizarRascunho(
        request.clienteId(), dataVenda, request.observacao(), itens, preparacao.total(), agora);
    Venda salva = salvar(venda);
    return montarRespostas(List.of(salva), contexto.id()).get(0);
  }

  @Transactional
  public void excluir(UUID id) {
    Contexto contexto = empresaAtiva.obterContexto();
    Venda venda = buscarVenda(id, contexto.id());
    venda.validarRascunho();
    vendaRepositorio.excluir(venda);
  }

  @Transactional
  public VendaResponse confirmar(UUID id, ConfirmacaoVendaRequest request, UUID usuarioId) {
    Contexto contexto = empresaAtiva.obterContexto();
    Venda venda = buscarVenda(id, contexto.id());
    venda.validarRascunho();
    validarVersao(venda, request.versao());
    if (venda.getItens().isEmpty()) {
      throw new ErroDeNegocio(
          422,
          "SALE_WITHOUT_ITEMS",
          "Venda sem itens",
          "Adicione ao menos um item antes de confirmar a venda.");
    }
    if (venda.getTotal().signum() <= 0) {
      throw new ErroDeNegocio(
          422,
          "SALE_TOTAL_ZERO",
          "Total da venda igual a zero",
          "O total da venda precisa ser maior que zero para gerar a cobrança.");
    }
    validarClienteAtivo(contexto.id(), venda.getClienteId());
    validarItensAtivos(contexto.id(), venda.getItens());

    int parcelas = request.parcelas() == null ? 1 : request.parcelas();
    if (parcelas < 1 || parcelas > 12) {
      throw validacaoCampo("parcelas", "deve estar entre 1 e 12");
    }
    LocalDate primeiroVencimento =
        request.primeiroVencimento() == null ? venda.getDataVenda() : request.primeiroVencimento();
    if (primeiroVencimento.isBefore(venda.getDataVenda())) {
      throw validacaoCampo("primeiroVencimento", "não pode ser anterior à data da venda");
    }
    List<ParcelaVenda> parcelasCalculadas =
        CalculadoraVenda.gerarParcelas(venda.getTotal(), parcelas, primeiroVencimento);

    Instant agora = clock.instant();
    int numero = contadorNumeracaoRepositorio.proximoNumero(contexto.id(), TIPO_NUMERACAO);
    venda.confirmar(numero, usuarioId, agora);
    Venda salva = salvar(venda);
    auditoriaService.registrar(
        contexto.id(), ENTIDADE_AUDITORIA, salva.getId(), ACAO_CONFIRMACAO, usuarioId, agora, null);

    List<ContaReceberResumo> geradas = new ArrayList<>();
    DadosGeracao dadosGeracao =
        new DadosGeracao(
            contexto.id(),
            salva.getId(),
            salva.getClienteId(),
            numero,
            salva.getTotal(),
            salva.getDataVenda(),
            parcelasCalculadas,
            usuarioId,
            agora);
    for (ContasReceberDaVenda implementacao : contasReceberDaVenda) {
      List<ContaReceberResumo> resultado = implementacao.gerar(dadosGeracao);
      if (resultado != null) {
        geradas.addAll(resultado);
      }
    }
    if (!contasReceberDaVenda.isEmpty() && geradas.isEmpty()) {
      throw new ErroDeNegocio(
          422,
          "SALE_WITHOUT_RECEIVABLES",
          "Venda sem contas a receber",
          "A confirmação da venda não gerou contas a receber.");
    }
    return montarRespostas(List.of(salva), contexto.id()).get(0);
  }

  @Transactional
  public VendaResponse cancelar(UUID id, CancelamentoVendaRequest request, UUID usuarioId) {
    Contexto contexto = empresaAtiva.obterContexto();
    Venda venda = buscarVenda(id, contexto.id());
    if (venda.getStatus() != StatusVenda.CONFIRMADA) {
      throw new ErroDeNegocio(
          422,
          "SALE_INVALID_STATUS",
          "Situação da venda incompatível",
          "Somente vendas confirmadas podem ser canceladas.");
    }
    validarVersao(venda, request.versao());
    Instant agora = clock.instant();
    venda.cancelar(usuarioId, request.motivo(), agora);
    Venda salva = salvar(venda);
    auditoriaService.registrar(
        contexto.id(),
        ENTIDADE_AUDITORIA,
        salva.getId(),
        ACAO_CANCELAMENTO,
        usuarioId,
        agora,
        salva.getMotivoCancelamento());
    DadosCancelamento dadosCancelamento =
        new DadosCancelamento(
            contexto.id(), salva.getId(), usuarioId, salva.getMotivoCancelamento(), agora);
    for (ContasReceberDaVenda implementacao : contasReceberDaVenda) {
      implementacao.cancelar(dadosCancelamento);
    }
    return montarRespostas(List.of(salva), contexto.id()).get(0);
  }

  @Transactional(readOnly = true)
  public VendaResponse consultar(UUID id) {
    Contexto contexto = empresaAtiva.obterContexto();
    Venda venda = buscarVenda(id, contexto.id());
    return montarRespostas(List.of(venda), contexto.id()).get(0);
  }

  private Preparacao preparar(UUID empresaId, VendaRequest request) {
    List<FieldValidationError> errosCampos = new ArrayList<>();
    List<LinhaParse> linhas = new ArrayList<>();
    if (request.itens().size() > 100) {
      errosCampos.add(new FieldValidationError("itens", "deve conter no máximo 100 itens"));
    }
    for (int indice = 0; indice < request.itens().size(); indice++) {
      ItemVendaRequest item = request.itens().get(indice);
      if (item == null) {
        continue;
      }
      BigDecimal quantidade = parseQuantidade(item.quantidade());
      if (quantidade == null) {
        errosCampos.add(
            new FieldValidationError(
                "itens[" + indice + "].quantidade",
                "deve ser um decimal maior que zero com até 3 casas e no máximo 999999.999"));
      }
      BigDecimal precoInformado = null;
      if (item.precoUnitario() != null) {
        precoInformado = parsePreco(item.precoUnitario());
        if (precoInformado == null) {
          errosCampos.add(
              new FieldValidationError(
                  "itens[" + indice + "].precoUnitario",
                  "deve ser um decimal maior ou igual a zero com até 2 casas e no máximo 9999999999.99"));
        }
      }
      linhas.add(new LinhaParse(indice, item, quantidade, precoInformado));
    }
    if (!errosCampos.isEmpty()) {
      throw validacao(errosCampos);
    }

    consultaCliente
        .buscarPorId(empresaId, request.clienteId())
        .filter(ClienteResumo::ativo)
        .orElseThrow(VendaService::clienteInvalido);

    Collection<UUID> idsCatalogo =
        linhas.stream()
            .map(linha -> linha.item().itemCatalogoId())
            .filter(id -> id != null)
            .toList();
    Map<UUID, ItemResumo> catalogo = consultaItemCatalogo.buscarPorIds(empresaId, idsCatalogo);
    List<FieldValidationError> errosItens = new ArrayList<>();
    for (LinhaParse linha : linhas) {
      ItemResumo itemCatalogo = catalogo.get(linha.item().itemCatalogoId());
      if (itemCatalogo == null || !itemCatalogo.ativo()) {
        errosItens.add(
            new FieldValidationError(
                "itens[" + linha.indice() + "].itemCatalogoId", "Item inexistente ou inativo."));
      }
    }
    if (!errosItens.isEmpty()) {
      throw itemInvalido(errosItens);
    }

    List<ItemCalculado> calculados = new ArrayList<>();
    BigDecimal totalVenda = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
    for (LinhaParse linha : linhas) {
      ItemResumo itemCatalogo = catalogo.get(linha.item().itemCatalogoId());
      BigDecimal preco =
          linha.precoInformado() == null
              ? itemCatalogo.preco().setScale(2, RoundingMode.UNNECESSARY)
              : linha.precoInformado();
      BigDecimal totalItem = CalculadoraVenda.calcularTotalItem(linha.quantidade(), preco);
      totalVenda = CalculadoraVenda.somarTotal(totalVenda, totalItem);
      calculados.add(
          new ItemCalculado(linha.indice(), itemCatalogo, linha.quantidade(), preco, totalItem));
    }
    return new Preparacao(calculados, totalVenda);
  }

  private List<ItemVenda> montarItens(UUID empresaId, List<ItemCalculado> itens, Instant agora) {
    List<ItemVenda> resultado = new ArrayList<>();
    for (ItemCalculado item : itens) {
      ItemResumo catalogo = item.catalogo();
      resultado.add(
          new ItemVenda(
              empresaId,
              catalogo.id(),
              item.indice(),
              catalogo.codigo(),
              catalogo.nome(),
              catalogo.tipo(),
              catalogo.unidade(),
              item.quantidade(),
              item.precoUnitario(),
              item.total(),
              agora));
    }
    return resultado;
  }

  private void validarClienteAtivo(UUID empresaId, UUID clienteId) {
    consultaCliente
        .buscarPorId(empresaId, clienteId)
        .filter(ClienteResumo::ativo)
        .orElseThrow(VendaService::clienteInvalido);
  }

  private void validarItensAtivos(UUID empresaId, List<ItemVenda> itens) {
    Collection<UUID> ids = itens.stream().map(ItemVenda::getItemCatalogoId).toList();
    Map<UUID, ItemResumo> catalogo = consultaItemCatalogo.buscarPorIds(empresaId, ids);
    List<FieldValidationError> erros = new ArrayList<>();
    for (ItemVenda item : itens) {
      ItemResumo catalogoItem = catalogo.get(item.getItemCatalogoId());
      if (catalogoItem == null || !catalogoItem.ativo()) {
        erros.add(
            new FieldValidationError(
                "itens[" + item.getOrdem() + "].itemCatalogoId", "Item inexistente ou inativo."));
      }
    }
    if (!erros.isEmpty()) {
      throw itemInvalido(erros);
    }
  }

  private List<VendaResponse> montarRespostas(List<Venda> vendas, UUID empresaId) {
    if (vendas.isEmpty()) {
      return List.of();
    }
    Set<UUID> vendaIds = new LinkedHashSet<>();
    Set<UUID> clienteIds = new LinkedHashSet<>();
    Set<UUID> usuarioIds = new LinkedHashSet<>();
    for (Venda venda : vendas) {
      vendaIds.add(venda.getId());
      clienteIds.add(venda.getClienteId());
      if (venda.getConfirmadaPor() != null) {
        usuarioIds.add(venda.getConfirmadaPor());
      }
      if (venda.getCanceladaPor() != null) {
        usuarioIds.add(venda.getCanceladaPor());
      }
    }
    Map<UUID, List<RegistroAuditoriaResumo>> auditorias =
        auditoriaService.listarPorEntidades(empresaId, ENTIDADE_AUDITORIA, vendaIds);
    auditorias
        .values()
        .forEach(lista -> lista.forEach(registro -> usuarioIds.add(registro.usuarioId())));
    Map<UUID, String> nomesUsuarios = consultaUsuario.nomesPorIds(usuarioIds);
    Map<UUID, ClienteResumo> clientes = consultaCliente.buscarPorIds(empresaId, clienteIds);
    Map<UUID, List<ContaReceberResumo>> contasPorVenda = new LinkedHashMap<>();
    for (ContasReceberDaVenda implementacao : contasReceberDaVenda) {
      List<ContaReceberResumo> contas = implementacao.resumir(empresaId, vendaIds);
      if (contas != null) {
        contas.forEach(
            conta ->
                contasPorVenda
                    .computeIfAbsent(conta.vendaId(), id -> new ArrayList<>())
                    .add(conta));
      }
    }

    List<VendaResponse> respostas = new ArrayList<>();
    for (Venda venda : vendas) {
      ClienteResumo cliente = clientes.get(venda.getClienteId());
      VendaClienteResponse clienteResposta =
          new VendaClienteResponse(
              venda.getClienteId(),
              cliente == null ? null : cliente.nome(),
              cliente == null ? null : cliente.documento());
      List<ItemVendaResponse> itensResposta =
          venda.getItens().stream()
              .map(
                  item ->
                      new ItemVendaResponse(
                          item.getId(),
                          item.getItemCatalogoId(),
                          item.getCodigo(),
                          item.getNome(),
                          item.getTipo(),
                          item.getUnidade(),
                          formatar(item.getQuantidade(), 3),
                          formatar(item.getPrecoUnitario(), 2),
                          formatar(item.getTotal(), 2)))
              .toList();
      List<ContaReceberVendaResponse> contasResposta =
          contasPorVenda.getOrDefault(venda.getId(), List.of()).stream()
              .map(
                  conta ->
                      new ContaReceberVendaResponse(
                          conta.id(),
                          conta.parcela(),
                          conta.totalParcelas(),
                          formatar(conta.valor(), 2),
                          conta.vencimento()))
              .toList();
      List<HistoricoVendaResponse> historicoResposta =
          auditorias.getOrDefault(venda.getId(), List.of()).stream()
              .map(
                  registro ->
                      new HistoricoVendaResponse(
                          registro.acao(),
                          nomesUsuarios.get(registro.usuarioId()),
                          registro.ocorridoEm(),
                          registro.detalhe()))
              .toList();
      respostas.add(
          new VendaResponse(
              venda.getId(),
              venda.getNumero(),
              venda.getStatus(),
              clienteResposta,
              venda.getDataVenda(),
              venda.getObservacao(),
              itensResposta,
              formatar(venda.getTotal(), 2),
              venda.getConfirmadaEm(),
              usuarioResumo(venda.getConfirmadaPor(), nomesUsuarios),
              venda.getCanceladaEm(),
              usuarioResumo(venda.getCanceladaPor(), nomesUsuarios),
              venda.getMotivoCancelamento(),
              contasResposta,
              historicoResposta,
              venda.getCriadoEm(),
              venda.getAtualizadoEm(),
              venda.getVersao()));
    }
    return respostas;
  }

  private Venda salvar(Venda venda) {
    try {
      return vendaRepositorio.salvar(venda);
    } catch (ObjectOptimisticLockingFailureException conflito) {
      throw versaoDesatualizada();
    }
  }

  private Venda buscarVenda(UUID id, UUID empresaId) {
    return vendaRepositorio
        .buscarPorIdEEmpresa(id, empresaId)
        .orElseThrow(
            () ->
                new ErroDeNegocio(
                    404,
                    "SALE_NOT_FOUND",
                    "Venda não encontrada",
                    "A venda não existe na empresa ativa."));
  }

  private static void validarVersao(Venda venda, Long versaoRecebida) {
    if (versaoRecebida == null) {
      throw validacaoCampo("versao", "é obrigatório");
    }
    if (venda.getVersao() != versaoRecebida) {
      throw versaoDesatualizada();
    }
  }

  private static void validarPaginacao(int page, int size) {
    if (page < 0 || size < 1 || size > 100) {
      throw new ErroDeNegocio(
          400,
          "VALIDATION_ERROR",
          "Dados inválidos",
          "page deve ser maior ou igual a 0 e size deve estar entre 1 e 100.");
    }
  }

  private static String validarOrdenacao(String sort) {
    if (sort == null || sort.isBlank()) {
      return "dataVenda,desc";
    }
    String[] partes = sort.split(",", -1);
    if (partes.length > 2 || !CAMPOS_ORDENACAO.contains(partes[0])) {
      throw validacaoCampo(
          "sort", "deve ser um dos campos permitidos: dataVenda, numero, total, criadoEm");
    }
    if (partes.length == 2
        && !"asc".equalsIgnoreCase(partes[1])
        && !"desc".equalsIgnoreCase(partes[1])) {
      throw validacaoCampo("sort", "direção deve ser asc ou desc");
    }
    return sort;
  }

  private static String normalizarBusca(String q) {
    if (q == null || q.isBlank()) {
      return null;
    }
    return q.trim();
  }

  private static Integer parseNumeroBusca(String busca) {
    if (busca == null || !NUMERO_PATTERN.matcher(busca).matches()) {
      return null;
    }
    try {
      return Integer.valueOf(busca);
    } catch (NumberFormatException excecao) {
      return null;
    }
  }

  private static BigDecimal parseQuantidade(String valor) {
    if (valor == null || !QUANTIDADE_PATTERN.matcher(valor).matches()) {
      return null;
    }
    BigDecimal quantidade = new BigDecimal(valor);
    if (quantidade.signum() <= 0 || quantidade.compareTo(CalculadoraVenda.QUANTIDADE_MAXIMA) > 0) {
      return null;
    }
    return quantidade.setScale(3, RoundingMode.UNNECESSARY);
  }

  private static BigDecimal parsePreco(String valor) {
    if (valor == null || !PRECO_PATTERN.matcher(valor).matches()) {
      return null;
    }
    BigDecimal preco = new BigDecimal(valor);
    if (preco.signum() < 0 || preco.compareTo(CalculadoraVenda.PRECO_MAXIMO) > 0) {
      return null;
    }
    return preco.setScale(2, RoundingMode.UNNECESSARY);
  }

  private LocalDate dataVendaOuHoje(LocalDate dataVenda, String fusoHorario) {
    if (dataVenda != null) {
      return dataVenda;
    }
    return LocalDate.now(clock.withZone(ZoneId.of(fusoHorario)));
  }

  private static String formatar(BigDecimal valor, int casas) {
    return valor.setScale(casas, RoundingMode.HALF_UP).toPlainString();
  }

  private static UsuarioResumoResponse usuarioResumo(
      UUID usuarioId, Map<UUID, String> nomesUsuarios) {
    if (usuarioId == null) {
      return null;
    }
    return new UsuarioResumoResponse(usuarioId, nomesUsuarios.get(usuarioId));
  }

  private static ErroDeNegocio validacao(List<FieldValidationError> erros) {
    return new ErroDeNegocio(
        400, "VALIDATION_ERROR", "Dados inválidos", "Um ou mais campos são inválidos.", erros);
  }

  private static ErroDeNegocio validacaoCampo(String campo, String mensagem) {
    return validacao(List.of(new FieldValidationError(campo, mensagem)));
  }

  private static ErroDeNegocio clienteInvalido() {
    return new ErroDeNegocio(
        422, "CUSTOMER_INVALID", "Cliente inválido", "Selecione um cliente ativo da empresa.");
  }

  private static ErroDeNegocio itemInvalido(List<FieldValidationError> erros) {
    return new ErroDeNegocio(
        422, "ITEM_INVALID", "Item inválido", "Um ou mais itens são inválidos.", erros);
  }

  private static ErroDeNegocio versaoDesatualizada() {
    return new ErroDeNegocio(
        409,
        "VERSION_CONFLICT",
        "Conflito de versão",
        "A venda foi alterada por outra operação. Consulte os dados atuais e tente novamente.");
  }

  private record LinhaParse(
      int indice, ItemVendaRequest item, BigDecimal quantidade, BigDecimal precoInformado) {}

  private record ItemCalculado(
      int indice,
      ItemResumo catalogo,
      BigDecimal quantidade,
      BigDecimal precoUnitario,
      BigDecimal total) {}

  private record Preparacao(List<ItemCalculado> itens, BigDecimal total) {}
}
