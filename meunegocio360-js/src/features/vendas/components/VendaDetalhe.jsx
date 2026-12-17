import { Button, Card, Table } from 'react-bootstrap'
import { Link } from 'react-router'
import { useAuth } from '../../auth'
import { formatDocument } from '../../../shared/lib/companyFormatting.js'
import { formatBrlCurrency } from '../../../shared/lib/currencyFormatting.js'
import {
  formatDateBr,
  formatDateTimeInTimeZone,
} from '../../../shared/lib/dateFormatting.js'
import { quantityApiToInput } from '../../../shared/lib/money.js'
import { ACCESS_PROFILES } from '../../../shared/lib/accessProfiles.js'
import { VendaStatusBadge } from './VendaStatusBadge.jsx'

function formatClienteDocumento(documento) {
  if (!documento) {
    return '—'
  }
  const digits = String(documento).replace(/\D/g, '')
  return formatDocument(digits, digits.length === 14 ? 'JURIDICA' : 'FISICA')
}

function descricaoHistorico(registro, timeZone) {
  const quando = formatDateTimeInTimeZone(registro.ocorridoEm, timeZone)
  if (registro.acao === 'VENDA_CONFIRMADA') {
    return `Confirmada por ${registro.usuario || 'usuário'} em ${quando}.`
  }
  if (registro.acao === 'VENDA_CANCELADA') {
    return `Cancelada por ${registro.usuario || 'usuário'} em ${quando}: ${registro.detalhe || 'sem motivo informado'}.`
  }
  return `${registro.acao} em ${quando}.`
}

export function VendaDetalhe({ venda, empresa, onCancelar, cancelButtonRef }) {
  const { user } = useAuth()
  const timeZone = empresa?.fusoHorario || 'America/Sao_Paulo'
  const cancelada = venda.status === 'CANCELADA'
  const confirmada = venda.status === 'CONFIRMADA'
  const isAdmin = user?.perfil === ACCESS_PROFILES.ADMIN
  const contas = venda.contasReceber || []
  const historico = venda.historico || []

  return (
    <div className="container py-4 py-md-5">
      <div className="d-flex flex-column flex-sm-row align-items-sm-start justify-content-between gap-3 mb-4">
        <div>
          <p className="mb-1">
            <Link to="/vendas">Voltar para vendas</Link>
          </p>
          <div className="d-flex flex-wrap align-items-center gap-2">
            <h1 className="h2 mb-0">
              {venda.numero ? `Venda nº ${venda.numero}` : 'Venda'}
            </h1>
            <VendaStatusBadge status={venda.status} />
          </div>
        </div>
        {confirmada && (
          <Button
            ref={cancelButtonRef}
            type="button"
            variant="outline-danger"
            onClick={onCancelar}
          >
            Cancelar venda
          </Button>
        )}
      </div>

      {cancelada && (
        <div className="alert alert-warning" role="status">
          Venda cancelada em{' '}
          {formatDateTimeInTimeZone(venda.canceladaEm, timeZone)} por{' '}
          {venda.canceladaPor?.nome || 'usuário'}. Motivo:{' '}
          {venda.motivoCancelamento || '—'}.
        </div>
      )}

      <Card className="shadow-sm mb-4">
        <Card.Body className="p-3 p-md-4">
          <h2 className="h4">Dados da venda</h2>
          <dl className="row mb-0">
            <div className="col-12 col-md-6">
              <dt>Cliente</dt>
              <dd>
                {venda.cliente?.nome || '—'}
                <span className="d-block text-body-secondary">
                  {formatClienteDocumento(venda.cliente?.documento)}
                </span>
              </dd>
            </div>
            <div className="col-6 col-md-3">
              <dt>Data da venda</dt>
              <dd>{formatDateBr(venda.dataVenda)}</dd>
            </div>
            <div className="col-6 col-md-3">
              <dt>Total</dt>
              <dd>{formatBrlCurrency(venda.total)}</dd>
            </div>
            <div className="col-12">
              <dt>Observação</dt>
              <dd className="mb-0">{venda.observacao || '—'}</dd>
            </div>
          </dl>
        </Card.Body>
      </Card>

      <Card className="shadow-sm mb-4">
        <Card.Body className="p-3 p-md-4">
          <h2 className="h4">Itens</h2>
          <Table responsive className="align-middle mb-0">
            <caption className="visually-hidden">Itens da venda</caption>
            <thead>
              <tr>
                <th scope="col">Item</th>
                <th scope="col">Quantidade</th>
                <th scope="col">Preço unitário</th>
                <th scope="col">Total</th>
              </tr>
            </thead>
            <tbody>
              {(venda.itens || []).map((item) => (
                <tr key={item.id}>
                  <td>
                    <span className="fw-semibold">{item.nome}</span>
                    <span className="d-block small text-body-secondary">
                      {item.codigo || 'Sem código'} ·{' '}
                      {item.tipo === 'SERVICO' ? 'Serviço' : 'Produto'}
                    </span>
                  </td>
                  <td>
                    {quantityApiToInput(item.quantidade)} {item.unidade}
                  </td>
                  <td>{formatBrlCurrency(item.precoUnitario)}</td>
                  <td>{formatBrlCurrency(item.total)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Card.Body>
      </Card>

      <Card className="shadow-sm mb-4">
        <Card.Body className="p-3 p-md-4">
          <h2 className="h4">Contas a receber geradas</h2>
          {contas.length === 0 ? (
            <p className="mb-0 text-body-secondary">
              Nenhuma conta a receber gerada.
            </p>
          ) : (
            <ul className="list-group list-group-flush">
              {contas.map((conta) => (
                <li
                  key={conta.id}
                  className="list-group-item px-0 d-flex flex-column flex-sm-row justify-content-between gap-2"
                >
                  <span>
                    Parcela {conta.parcela}/{conta.totalParcelas} · vencimento{' '}
                    {formatDateBr(conta.vencimento)} ·{' '}
                    {formatBrlCurrency(conta.valor)}
                  </span>
                  {isAdmin && (
                    <Link to={`/contas-receber/${conta.id}`}>
                      Ver conta a receber
                    </Link>
                  )}
                </li>
              ))}
            </ul>
          )}
        </Card.Body>
      </Card>

      <Card className="shadow-sm">
        <Card.Body className="p-3 p-md-4">
          <h2 className="h4">Histórico</h2>
          {historico.length === 0 ? (
            <p className="mb-0 text-body-secondary">
              Nenhum registro de histórico.
            </p>
          ) : (
            <ol className="mb-0">
              {historico.map((registro, index) => (
                <li key={`${registro.acao}-${registro.ocorridoEm}-${index}`}>
                  {descricaoHistorico(registro, timeZone)}
                </li>
              ))}
            </ol>
          )}
        </Card.Body>
      </Card>
    </div>
  )
}
