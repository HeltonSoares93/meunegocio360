import { useEffect } from 'react'
import { Card } from 'react-bootstrap'
import { useLocation, useNavigate } from 'react-router'
import { useEmpresa } from '../../empresa'
import { todayInTimeZone } from '../../../shared/lib/dateFormatting.js'
import VendaForm from '../components/VendaForm.jsx'
import { useVendaActions } from '../hooks/useVendas.js'

function VendaFormPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const { empresa } = useEmpresa()
  const actions = useVendaActions()
  const initialDate = todayInTimeZone(
    empresa?.fusoHorario || 'America/Sao_Paulo',
  )

  useEffect(() => {
    document.title = 'Nova venda | MeuNegocio360'
  }, [])

  const save = async (payload, mode) => {
    const saved = await actions.cadastrar(payload)
    navigate(`/vendas/${saved.id}`, {
      replace: true,
      state: {
        vendaFeedback: 'Rascunho salvo.',
        openConfirm: mode === 'confirm',
      },
    })
  }

  return (
    <div className="container py-4 py-md-5">
      <div className="row justify-content-center">
        <div className="col-12 col-xl-10">
          <Card className="shadow-sm">
            <Card.Body className="p-4 p-md-5">
              <h1 className="h2 mb-2">Nova venda</h1>
              <p className="text-body-secondary mb-4">
                Monte o pedido, confira o total e salve o rascunho.
              </p>
              <VendaForm
                initialDate={initialDate}
                pending={actions.salvando}
                onSubmit={save}
                onCancel={() =>
                  navigate(`/vendas${location.search}`, { replace: true })
                }
              />
            </Card.Body>
          </Card>
        </div>
      </div>
    </div>
  )
}

export default VendaFormPage
