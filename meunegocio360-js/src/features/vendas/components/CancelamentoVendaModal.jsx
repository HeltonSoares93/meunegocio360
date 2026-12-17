import { useState } from 'react'
import { Button, Form, Modal } from 'react-bootstrap'
import { ErrorAlert } from '../../../shared/ui/ErrorAlert.jsx'

export function CancelamentoVendaModal({
  show,
  saving = false,
  errorMessage,
  onHide,
  onConfirm,
}) {
  const [motivo, setMotivo] = useState('')
  const [localError, setLocalError] = useState('')

  const submit = () => {
    const trimmed = motivo.trim()
    if (trimmed.length < 5 || trimmed.length > 300) {
      setLocalError('Informe o motivo com 5 a 300 caracteres.')
      return
    }
    setLocalError('')
    onConfirm(trimmed)
  }

  return (
    <Modal
      show={show}
      onHide={saving ? undefined : onHide}
      backdrop={saving ? 'static' : true}
      keyboard={!saving}
      centered
      aria-labelledby="cancelamento-venda-title"
    >
      <Modal.Header closeButton={!saving}>
        <Modal.Title id="cancelamento-venda-title">Cancelar venda</Modal.Title>
      </Modal.Header>
      <Modal.Body>
        {errorMessage && <ErrorAlert>{errorMessage}</ErrorAlert>}
        <p>
          As contas a receber em aberto desta venda também serão canceladas.
          Esta ação não pode ser desfeita.
        </p>
        <Form.Group controlId="cancelamento-motivo">
          <Form.Label>Motivo</Form.Label>
          <Form.Control
            as="textarea"
            rows={3}
            maxLength={300}
            value={motivo}
            onChange={(event) => setMotivo(event.target.value)}
            disabled={saving}
            isInvalid={Boolean(localError)}
            aria-invalid={Boolean(localError)}
            aria-describedby={
              localError
                ? 'cancelamento-motivo-error cancelamento-motivo-contador'
                : 'cancelamento-motivo-contador'
            }
          />
          <div className="d-flex justify-content-between">
            {localError && (
              <Form.Control.Feedback
                id="cancelamento-motivo-error"
                type="invalid"
                className="d-block"
                role="alert"
              >
                {localError}
              </Form.Control.Feedback>
            )}
            <small
              id="cancelamento-motivo-contador"
              className="text-body-secondary ms-auto"
            >
              {motivo.length}/300
            </small>
          </div>
        </Form.Group>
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
          variant="danger"
          onClick={submit}
          disabled={saving}
        >
          {saving ? 'Cancelando...' : 'Cancelar venda'}
        </Button>
      </Modal.Footer>
    </Modal>
  )
}
