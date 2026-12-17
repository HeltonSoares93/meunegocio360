import { useEffect, useRef, useState } from 'react'
import { Alert, Card, Spinner } from 'react-bootstrap'
import {
  Link,
  Navigate,
  useLocation,
  useNavigate,
  useParams,
} from 'react-router'
import { useEmpresa } from '../../empresa'
import { ApiError } from '../../../shared/lib/http.js'
import { ErrorAlert } from '../../../shared/ui/ErrorAlert.jsx'
import { CancelamentoVendaModal } from '../components/CancelamentoVendaModal.jsx'
import { ConfirmacaoVendaModal } from '../components/ConfirmacaoVendaModal.jsx'
import { VendaDetalhe } from '../components/VendaDetalhe.jsx'
import VendaForm from '../components/VendaForm.jsx'
import { useVenda, useVendaActions } from '../hooks/useVendas.js'

function VendaPage() {
  const { id } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const { empresa } = useEmpresa()
  const vendaQuery = useVenda(id)
  const actions = useVendaActions()
  const [feedback, setFeedback] = useState(
    location.state?.vendaFeedback || null,
  )
  const [confirmOpen, setConfirmOpen] = useState(
    Boolean(location.state?.openConfirm),
  )
  const [confirmError, setConfirmError] = useState(null)
  const [cancelOpen, setCancelOpen] = useState(false)
  const [cancelError, setCancelError] = useState(null)
  const [pageAlert, setPageAlert] = useState(null)
  const cancelButtonRef = useRef(null)

  useEffect(() => {
    document.title = vendaQuery.data?.numero
      ? `Venda nº ${vendaQuery.data.numero} | MeuNegocio360`
      : 'Venda | MeuNegocio360'
  }, [vendaQuery.data?.numero])

  if (vendaQuery.isPending) {
    return (
      <div className="container py-5" role="status" aria-live="polite">
        <h1 className="h2">Carregando venda</h1>
        <Spinner size="sm" animation="border" aria-hidden="true" /> Carregando
        venda...
      </div>
    )
  }

  if (
    vendaQuery.error instanceof ApiError &&
    vendaQuery.error.status === 403 &&
    vendaQuery.error.code === 'ACCESS_DENIED'
  ) {
    return <Navigate to="/acesso-negado" replace />
  }

  if (
    vendaQuery.error instanceof ApiError &&
    vendaQuery.error.status === 404 &&
    vendaQuery.error.code === 'SALE_NOT_FOUND'
  ) {
    return (
      <div className="container py-5">
        <h1 className="h2">Venda não encontrada</h1>
        <p>Esta venda não existe ou não pertence à empresa ativa.</p>
        <Link className="btn btn-primary" to="/vendas">
          Voltar para vendas
        </Link>
      </div>
    )
  }

  if (vendaQuery.isError) {
    return (
      <div className="container py-5">
        <h1 className="h2">Não foi possível carregar a venda</h1>
        <ErrorAlert onRetry={() => vendaQuery.refetch()}>
          Não foi possível carregar os dados da venda.
        </ErrorAlert>
        <Link className="btn btn-outline-dark" to="/vendas">
          Voltar para vendas
        </Link>
      </div>
    )
  }

  const venda = vendaQuery.data
  const isDraft = venda.status === 'RASCUNHO'

  const reload = async () => {
    const result = await vendaQuery.refetch()
    if (result.isError || !result.data) {
      throw result.error || new Error('Venda indisponível.')
    }
    setPageAlert(null)
    return result.data
  }

  const saveDraft = async (payload, mode) => {
    const saved = await actions.atualizar({
      ...payload,
      id: venda.id,
      versao: venda.versao,
    })
    setFeedback('Rascunho salvo.')
    setPageAlert(null)
    if (mode === 'confirm') {
      setConfirmError(null)
      setConfirmOpen(true)
    }
    return saved
  }

  const deleteDraft = async () => {
    await actions.excluir(venda.id)
    navigate('/vendas', {
      replace: true,
      state: { vendaFeedback: 'Rascunho excluído.' },
    })
  }

  const confirmar = async ({ parcelas, primeiroVencimento }) => {
    setConfirmError(null)
    try {
      const confirmada = await actions.confirmar({
        id: venda.id,
        versao: venda.versao,
        parcelas,
        primeiroVencimento,
      })
      setConfirmOpen(false)
      setFeedback(`Venda nº ${confirmada.numero} confirmada.`)
      setPageAlert(null)
    } catch (error) {
      if (!(error instanceof ApiError)) {
        setConfirmError('Não foi possível confirmar a venda. Tente novamente.')
        return
      }
      if (error.status === 403 && error.code === 'ACCESS_DENIED') {
        navigate('/acesso-negado', { replace: true })
        return
      }
      if (error.status === 422 && error.code === 'COMPANY_NOT_ACTIVE') {
        setConfirmOpen(false)
        setPageAlert({ companyInactive: true })
        return
      }
      if (
        (error.status === 409 && error.code === 'VERSION_CONFLICT') ||
        (error.status === 422 && error.code === 'SALE_INVALID_STATUS')
      ) {
        setConfirmOpen(false)
        setPageAlert({
          message:
            error.code === 'VERSION_CONFLICT'
              ? 'Os dados da venda foram alterados por outra operação. Recarregue os dados para continuar.'
              : 'Esta venda mudou de situação e a operação não é mais possível.',
          reload: true,
        })
        return
      }
      if (error.status === 422 && error.code === 'SALE_WITHOUT_ITEMS') {
        setConfirmError('Adicione ao menos um item para confirmar a venda.')
        return
      }
      if (error.status === 422 && error.code === 'SALE_TOTAL_ZERO') {
        setConfirmError(
          'O total da venda precisa ser maior que zero para gerar a cobrança.',
        )
        return
      }
      if (error.status === 422 && error.code === 'SALE_TOTAL_LIMIT_EXCEEDED') {
        setConfirmError(
          'O total do item ou da venda excede o limite permitido.',
        )
        return
      }
      setConfirmError(
        'Não foi possível confirmar a venda. Verifique sua conexão e tente novamente.',
      )
    }
  }

  const cancelar = async (motivo) => {
    setCancelError(null)
    try {
      await actions.cancelar({
        id: venda.id,
        versao: venda.versao,
        motivo,
      })
      setCancelOpen(false)
      setFeedback('Venda cancelada.')
      setPageAlert(null)
    } catch (error) {
      if (!(error instanceof ApiError)) {
        setCancelError('Não foi possível cancelar a venda. Tente novamente.')
        return
      }
      if (error.status === 403 && error.code === 'ACCESS_DENIED') {
        navigate('/acesso-negado', { replace: true })
        return
      }
      if (error.status === 422 && error.code === 'SALE_HAS_PAID_RECEIVABLES') {
        setCancelError(
          'Esta venda possui contas a receber já pagas e não pode ser cancelada. O financeiro precisa estornar os pagamentos antes.',
        )
        return
      }
      if (error.status === 422 && error.code === 'COMPANY_NOT_ACTIVE') {
        setCancelOpen(false)
        setPageAlert({ companyInactive: true })
        return
      }
      if (
        (error.status === 409 && error.code === 'VERSION_CONFLICT') ||
        (error.status === 422 && error.code === 'SALE_INVALID_STATUS')
      ) {
        setCancelOpen(false)
        setPageAlert({
          message:
            error.code === 'VERSION_CONFLICT'
              ? 'Os dados da venda foram alterados por outra operação. Recarregue os dados para continuar.'
              : 'Esta venda mudou de situação e a operação não é mais possível.',
          reload: true,
        })
        return
      }
      setCancelError(
        'Não foi possível cancelar a venda. Verifique sua conexão e tente novamente.',
      )
    }
  }

  const closeCancel = () => {
    if (actions.cancelando) {
      return
    }
    setCancelOpen(false)
    setCancelError(null)
    cancelButtonRef.current?.focus()
  }

  return (
    <>
      {feedback && !isDraft && (
        <div className="container pt-4">
          <Alert variant="success" role="status" aria-live="polite">
            {feedback}
          </Alert>
        </div>
      )}

      {pageAlert && (
        <div className="container pt-4">
          {pageAlert.companyInactive ? (
            <ErrorAlert>
              Cadastre ou ative a empresa para continuar.{' '}
              <Link to="/empresa">Acessar empresa</Link>
            </ErrorAlert>
          ) : (
            <ErrorAlert
              onRetry={pageAlert.reload ? reload : undefined}
              retryLabel={pageAlert.reload ? 'Recarregar dados' : undefined}
            >
              {pageAlert.message}
            </ErrorAlert>
          )}
        </div>
      )}

      {isDraft ? (
        <div className="container py-4 py-md-5">
          <div className="row justify-content-center">
            <div className="col-12 col-xl-10">
              <Card className="shadow-sm">
                <Card.Body className="p-4 p-md-5">
                  <div className="d-flex flex-wrap align-items-center gap-2 mb-2">
                    <h1 className="h2 mb-0">Editar rascunho de venda</h1>
                  </div>
                  <p className="text-body-secondary mb-4">
                    Venda ainda não confirmada. Número será atribuído na
                    confirmação.
                  </p>
                  {feedback && (
                    <Alert role="status" variant="success">
                      {feedback}
                    </Alert>
                  )}
                  <VendaForm
                    key={`${venda.id}-${venda.versao}`}
                    venda={venda}
                    pending={actions.salvando}
                    deleting={actions.excluindo}
                    onSubmit={saveDraft}
                    onDelete={deleteDraft}
                    onReload={reload}
                    onCancel={() => navigate('/vendas', { replace: true })}
                  />
                </Card.Body>
              </Card>
            </div>
          </div>
          {confirmOpen && (
            <ConfirmacaoVendaModal
              show
              venda={venda}
              saving={actions.confirmando}
              errorMessage={confirmError}
              onHide={() => {
                if (!actions.confirmando) {
                  setConfirmOpen(false)
                  setConfirmError(null)
                }
              }}
              onConfirm={confirmar}
            />
          )}
        </div>
      ) : (
        <>
          <VendaDetalhe
            venda={venda}
            empresa={empresa}
            cancelButtonRef={cancelButtonRef}
            onCancelar={() => {
              setCancelError(null)
              setCancelOpen(true)
            }}
          />
          {cancelOpen && (
            <CancelamentoVendaModal
              show
              saving={actions.cancelando}
              errorMessage={cancelError}
              onHide={closeCancel}
              onConfirm={cancelar}
            />
          )}
        </>
      )}
    </>
  )
}

export default VendaPage
