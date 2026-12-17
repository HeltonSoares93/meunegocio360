import { useState } from 'react'
import { Button, Form, Modal } from 'react-bootstrap'
import { formatDateBr } from '../../../shared/lib/dateFormatting.js'
import { ErrorAlert } from '../../../shared/ui/ErrorAlert.jsx'

export function ConfirmacaoVendaModal({
  show,
  venda,
  saving = false,
  errorMessage,
  onHide,
  onConfirm,
}) {
  const [parcelas, setParcelas] = useState('1')
  const [primeiroVencimento, setPrimeiroVencimento] = useState(
    venda?.dataVenda || '',
  )
  const [errors, setErrors] = useState({})

  const submit = () => {
    const number = Number(parcelas)
    const nextErrors = {}
    if (!Number.isInteger(number) || number < 1 || number > 12) {
      nextErrors.parcelas = 'Informe de 1 a 12 parcelas.'
    }
    if (!primeiroVencimento) {
      nextErrors.primeiroVencimento = 'Informe o primeiro vencimento.'
    } else if (venda && primeiroVencimento < venda.dataVenda) {
      nextErrors.primeiroVencimento =
        'O primeiro vencimento não pode ser anterior à data da venda.'
    }
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0) {
      return
    }
    onConfirm({ parcelas: number, primeiroVencimento })
  }

  const count = Number(parcelas) || 0
  const label = `${count} ${count === 1 ? 'conta' : 'contas'}`

  return (
    <Modal
      show={show}
      onHide={saving ? undefined : onHide}
      backdrop={saving ? 'static' : true}
      keyboard={!saving}
      centered
      aria-labelledby="confirmacao-venda-title"
    >
      <Modal.Header closeButton={!saving}>
        <Modal.Title id="confirmacao-venda-title">Confirmar venda</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        {errorMessage && <ErrorAlert>{errorMessage}</ErrorAlert>}
        <p>
          A venda gerará {label} a receber, a primeira com vencimento em{' '}
          {primeiroVencimento
            ? formatDateBr(primeiroVencimento)
            : 'data a informar'}
          .
        </p>
        <Form noValidate onSubmit={(event) => event.preventDefault()}>
          <Form.Group className="mb-3" controlId="confirmacao-parcelas">
            <Form.Label>Parcelas</Form.Label>
            <Form.Select
              value={parcelas}
              onChange={(event) => setParcelas(event.target.value)}
              disabled={saving}
              isInvalid={Boolean(errors.parcelas)}
              aria-invalid={Boolean(errors.parcelas)}
              aria-describedby={
                errors.parcelas ? 'confirmacao-parcelas-error' : undefined
              }
            >
              {Array.from({ length: 12 }, (_, index) => index + 1).map(
                (option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ),
              )}
            </Form.Select>
            <Form.Control.Feedback
              id="confirmacao-parcelas-error"
              type="invalid"
              role={errors.parcelas ? 'alert' : undefined}
            >
              {errors.parcelas}
            </Form.Control.Feedback>
          </Form.Group>
          <Form.Group className="mb-3" controlId="confirmacao-vencimento">
            <Form.Label>Primeiro vencimento</Form.Label>
            <Form.Control
              type="date"
              min={venda?.dataVenda}
              value={primeiroVencimento}
              onChange={(event) => setPrimeiroVencimento(event.target.value)}
              disabled={saving}
              isInvalid={Boolean(errors.primeiroVencimento)}
              aria-invalid={Boolean(errors.primeiroVencimento)}
              aria-describedby={
                errors.primeiroVencimento
                  ? 'confirmacao-vencimento-error'
                  : undefined
              }
            />
            <Form.Control.Feedback
              id="confirmacao-vencimento-error"
              type="invalid"
              role={errors.primeiroVencimento ? 'alert' : undefined}
            >
              {errors.primeiroVencimento}
            </Form.Control.Feedback>
          </Form.Group>
        </Form>
      </Modal.Body>
      <Modal.Footer>
        <Button
          type="button"
          variant="outline-dark"
          onClick={onHide}
          disabled={saving}
        >
          Voltar
        </Button>
        <Button
          type="button"
          variant="primary"
          onClick={submit}
          disabled={saving}
        >
          {saving ? 'Confirmando...' : 'Confirmar venda'}
        </Button>
      </Modal.Footer>
    </Modal>
  )
}
