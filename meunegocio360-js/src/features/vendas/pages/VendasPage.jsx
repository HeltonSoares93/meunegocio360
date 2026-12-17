import { useEffect, useState } from 'react'
import { Alert, Button, Card, Form, Spinner, Table } from 'react-bootstrap'
import { Link, Navigate, useLocation } from 'react-router'
import { ClienteSelect, useCliente } from '../../clientes'
import { formatBrlCurrency } from '../../../shared/lib/currencyFormatting.js'
import { formatDateBr } from '../../../shared/lib/dateFormatting.js'
import { ApiError } from '../../../shared/lib/http.js'
import { ErrorAlert } from '../../../shared/ui/ErrorAlert.jsx'
import { Paginacao } from '../../../shared/ui/Paginacao.jsx'
import { useBuscaVendas } from '../hooks/useVendas.js'
import { useVendasUrlFilters } from '../hooks/useVendasUrlFilters.js'
import { VendaStatusBadge } from '../components/VendaStatusBadge.jsx'

const PAGE_SIZE = 20

function VendasPage() {
  const location = useLocation()
  const filters = useVendasUrlFilters()
  const clienteQuery = useCliente(filters.clienteId || null)
  const [alertMessage] = useState(location.state?.vendaFeedback || null)
  const vendasQuery = useBuscaVendas({
    q: filters.appliedQuery,
    status: filters.status,
    clienteId: filters.clienteId || undefined,
    de: filters.de || undefined,
    ate: filters.ate || undefined,
    page: filters.page,
    size: PAGE_SIZE,
  })

  useEffect(() => {
    document.title = 'Vendas | MeuNegocio360'
  }, [])

  useEffect(() => {
    const data = vendasQuery.data
    if (
      data &&
      filters.page > 0 &&
      (data.totalPages === 0 || filters.page >= data.totalPages)
    ) {
      filters.setPage(Math.max(0, data.totalPages - 1))
    }
  }, [filters, vendasQuery.data])

  if (
    vendasQuery.error instanceof ApiError &&
    vendasQuery.error.status === 403 &&
    vendasQuery.error.code === 'ACCESS_DENIED'
  ) {
    return <Navigate to="/acesso-negado" replace />
  }

  const vendas = vendasQuery.data?.content || []
  const isEmpty = vendasQuery.isSuccess && vendas.length === 0
  const clienteSelecionado = filters.clienteId
    ? {
        id: filters.clienteId,
        nome: clienteQuery.data?.nome || '',
        documento: clienteQuery.data?.documento || '',
      }
    : null
  const companyInactive =
    vendasQuery.error instanceof ApiError &&
    vendasQuery.error.status === 422 &&
    vendasQuery.error.code === 'COMPANY_NOT_ACTIVE'

  return (
    <div className="container py-4 py-md-5">
      <div className="d-flex flex-column flex-sm-row align-items-sm-center justify-content-between gap-3 mb-4">
        <h1 className="h2 mb-0">Vendas</h1>
        <Button
          as={Link}
          to={`/vendas/nova${location.search}`}
          variant="primary"
        >
          Nova venda
        </Button>
      </div>

      {alertMessage && (
        <Alert variant="success" role="status" aria-live="polite">
          {alertMessage}
        </Alert>
      )}

      <Card className="shadow-sm mb-4">
        <Card.Body className="p-3 p-md-4">
          <div className="row g-3 mb-3">
            <Form.Group className="col-12 col-md-4" controlId="vendas-busca">
              <Form.Label>Buscar por número ou cliente</Form.Label>
              <Form.Control
                type="search"
                value={filters.query}
                onChange={(event) => filters.setQuery(event.target.value)}
                autoComplete="off"
              />
            </Form.Group>

            <Form.Group className="col-12 col-md-3" controlId="vendas-status">
              <Form.Label>Status</Form.Label>
              <Form.Select
                value={filters.status}
                onChange={(event) => filters.setStatus(event.target.value)}
              >
                <option value="TODAS">Todas</option>
                <option value="RASCUNHO">Rascunho</option>
                <option value="CONFIRMADA">Confirmada</option>
                <option value="CANCELADA">Cancelada</option>
              </Form.Select>
            </Form.Group>

            <Form.Group className="col-12 col-md-5" controlId="vendas-cliente">
              <ClienteSelect
                key={`${filters.clienteId}-${clienteQuery.data?.nome || ''}`}
                value={clienteSelecionado}
                onChange={(cliente) => filters.setClienteId(cliente?.id || '')}
                label="Cliente"
              />
              <div className="mt-1">
                <Button
                  type="button"
                  size="sm"
                  variant="outline-dark"
                  onClick={() => filters.setClienteId('')}
                  disabled={!filters.clienteId}
                >
                  Limpar cliente
                </Button>
              </div>
            </Form.Group>
          </div>

          <div className="row g-3 mb-3">
            <Form.Group className="col-6 col-md-3" controlId="vendas-de">
              <Form.Label>De</Form.Label>
              <Form.Control
                type="date"
                value={filters.de}
                onChange={(event) => filters.setDe(event.target.value)}
              />
            </Form.Group>
            <Form.Group className="col-6 col-md-3" controlId="vendas-ate">
              <Form.Label>Até</Form.Label>
              <Form.Control
                type="date"
                value={filters.ate}
                onChange={(event) => filters.setAte(event.target.value)}
              />
            </Form.Group>
          </div>

          {vendasQuery.isPending && (
            <div className="py-3" role="status" aria-live="polite">
              <Spinner size="sm" animation="border" aria-hidden="true" />{' '}
              Carregando vendas...
            </div>
          )}

          {companyInactive && (
            <ErrorAlert>
              Cadastre ou ative a empresa para acessar as vendas.{' '}
              <Link to="/empresa">Acessar empresa</Link>
            </ErrorAlert>
          )}

          {vendasQuery.isError && !companyInactive && (
            <ErrorAlert onRetry={() => vendasQuery.refetch()}>
              Não foi possível carregar as vendas.
            </ErrorAlert>
          )}

          {isEmpty &&
            (filters.hasFilters ? (
              <div className="py-3">
                <p>Nenhuma venda encontrada para os filtros aplicados.</p>
                <Button
                  type="button"
                  variant="outline-dark"
                  onClick={filters.clearFilters}
                >
                  Limpar filtros
                </Button>
              </div>
            ) : (
              <p className="py-3 mb-0">
                Nenhuma venda registrada. Registre a primeira venda.
              </p>
            ))}

          {vendasQuery.isSuccess && vendas.length > 0 && (
            <>
              <Table responsive hover className="align-middle">
                <caption className="visually-hidden">
                  Vendas registradas
                </caption>
                <thead>
                  <tr>
                    <th scope="col">Nº</th>
                    <th scope="col">Data</th>
                    <th scope="col">Cliente</th>
                    <th scope="col">Total</th>
                    <th scope="col">Status</th>
                    <th scope="col">Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {vendas.map((venda) => (
                    <tr key={venda.id}>
                      <td>{venda.numero ?? '—'}</td>
                      <td>{formatDateBr(venda.dataVenda)}</td>
                      <th scope="row">{venda.cliente?.nome || '—'}</th>
                      <td
                        className={
                          venda.status === 'CANCELADA'
                            ? 'text-decoration-line-through'
                            : undefined
                        }
                      >
                        {formatBrlCurrency(venda.total)}
                      </td>
                      <td>
                        <VendaStatusBadge status={venda.status} />
                      </td>
                      <td>
                        <Button
                          as={Link}
                          to={`/vendas/${venda.id}`}
                          size="sm"
                          variant="outline-dark"
                        >
                          Abrir
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </Table>
              <div className="d-flex flex-column flex-sm-row align-items-sm-center justify-content-between gap-3">
                <p className="mb-0">
                  {vendasQuery.data.totalElements} vendas encontradas
                </p>
                <Paginacao
                  page={vendasQuery.data.page}
                  totalPages={vendasQuery.data.totalPages}
                  onPageChange={filters.setPage}
                  label="Paginação de vendas"
                />
              </div>
            </>
          )}
        </Card.Body>
      </Card>
    </div>
  )
}

export default VendasPage
