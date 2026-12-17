import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useState } from 'react'
import { Alert, Button, Form } from 'react-bootstrap'
import { Controller, useFieldArray, useForm, useWatch } from 'react-hook-form'
import { Link, useNavigate } from 'react-router'
import { ItemCatalogoSelect } from '../../catalogo'
import { ClienteSelect } from '../../clientes'
import { ApiError } from '../../../shared/lib/http.js'
import {
  calculateLineTotalCents,
  formatCents,
  sumLineTotalsCents,
} from '../../../shared/lib/money.js'
import { ConfirmModal } from '../../../shared/ui/ConfirmModal.jsx'
import { CurrencyInput } from '../../../shared/ui/CurrencyInput.jsx'
import { ErrorAlert } from '../../../shared/ui/ErrorAlert.jsx'
import {
  defaultVendaFormValues,
  formToVendaPayload,
  vendaItemFromCatalogo,
  vendaSchema,
  vendaToFormValues,
} from '../schemas.js'

const tipoLabel = {
  PRODUTO: 'Produto',
  SERVICO: 'Serviço',
}

function toRhfPath(field) {
  if (field === 'clienteId') {
    return 'cliente'
  }
  return field.replace(/\[(\d+)\]/g, '.$1')
}

function VendaForm({
  venda = null,
  initialDate,
  pending = false,
  deleting = false,
  onSubmit,
  onDelete,
  onReload,
  onCancel,
}) {
  const navigate = useNavigate()
  const editing = Boolean(venda)
  const [formAlert, setFormAlert] = useState(null)
  const [itemParaAdicionar, setItemParaAdicionar] = useState(null)
  const [addSelectKey, setAddSelectKey] = useState(0)
  const [discardDialog, setDiscardDialog] = useState(false)
  const [deleteDialog, setDeleteDialog] = useState({
    show: false,
    message: '',
    reload: false,
  })

  const {
    control,
    register,
    handleSubmit,
    setError,
    clearErrors,
    setFocus,
    formState: { errors, isDirty },
  } = useForm({
    resolver: zodResolver(vendaSchema),
    defaultValues: venda
      ? vendaToFormValues(venda)
      : defaultVendaFormValues(initialDate),
    mode: 'onSubmit',
    reValidateMode: 'onChange',
  })
  const { fields, append, remove } = useFieldArray({
    control,
    name: 'itens',
  })
  const watchedItens = useWatch({ control, name: 'itens' }) || []
  const watchedObservacao = useWatch({ control, name: 'observacao' }) || ''
  const totalCents = sumLineTotalsCents(watchedItens)

  useEffect(() => {
    if (!isDirty) {
      return undefined
    }
    const handler = (event) => {
      event.preventDefault()
      event.returnValue = ''
    }
    window.addEventListener('beforeunload', handler)
    return () => window.removeEventListener('beforeunload', handler)
  }, [isDirty])

  useEffect(() => {
    if (errors.root?.message) {
      document.getElementById('venda-root-error')?.focus()
    }
  }, [errors.root?.message])

  const aplicarErroApi = (error) => {
    if (!(error instanceof ApiError)) {
      throw error
    }
    if (error.status === 403 && error.code === 'ACCESS_DENIED') {
      navigate('/acesso-negado', { replace: true })
      return
    }
    if (error.status === 422 && error.code === 'COMPANY_NOT_ACTIVE') {
      setFormAlert({ companyInactive: true })
      return
    }
    if (error.status === 409 && error.code === 'VERSION_CONFLICT') {
      setFormAlert({
        message:
          'Os dados da venda foram alterados por outra operação. Recarregue os dados para continuar.',
        reload: true,
      })
      return
    }
    if (error.status === 422 && error.code === 'SALE_INVALID_STATUS') {
      setFormAlert({
        message:
          'Esta venda mudou de situação e a operação não é mais possível.',
        reload: true,
      })
      return
    }
    if (error.status === 422 && error.code === 'CUSTOMER_INVALID') {
      setError('cliente', {
        type: 'server',
        message: 'Selecione um cliente ativo.',
      })
      document.getElementById('venda-cliente')?.focus()
      return
    }
    if (error.status === 422 && error.code === 'ITEM_INVALID') {
      const itemErrors = error.errors || []
      const indexes = []
      for (const itemError of itemErrors) {
        const match = /itens\[(\d+)\]/.exec(itemError.field || '')
        const index = match ? Number(match[1]) : null
        if (index !== null && index >= 0) {
          indexes.push(index)
          setError(`itens.${index}.itemCatalogoId`, {
            type: 'server',
            message:
              'Este item está inativo ou não existe mais. Remova-o ou escolha outro.',
          })
        }
      }
      if (indexes.length > 0) {
        setFocus(`itens.${indexes[0]}.quantidade`)
      } else {
        setError('root', {
          type: 'server',
          message:
            'Um ou mais itens estão inativos ou não existem mais. Revise os itens da venda.',
        })
      }
      return
    }
    if (error.status === 400 && error.code === 'VALIDATION_ERROR') {
      let firstPath = null
      for (const itemError of error.errors || []) {
        if (
          typeof itemError.field !== 'string' ||
          typeof itemError.message !== 'string'
        ) {
          continue
        }
        const path = toRhfPath(itemError.field)
        if (
          path === 'cliente' ||
          path === 'dataVenda' ||
          path === 'observacao' ||
          path.startsWith('itens.')
        ) {
          setError(path, { type: 'server', message: itemError.message })
          firstPath ||= path
        }
      }
      if (firstPath === 'cliente') {
        document.getElementById('venda-cliente')?.focus()
      } else if (firstPath) {
        setFocus(
          firstPath.endsWith('.itemCatalogoId')
            ? `${firstPath.slice(0, -'.itemCatalogoId'.length)}.quantidade`
            : firstPath,
        )
      } else {
        setFormAlert({
          message: 'Revise os dados informados e tente novamente.',
        })
      }
      return
    }
    if (error.status === 422 && error.code === 'SALE_WITHOUT_ITEMS') {
      setError('root', {
        type: 'server',
        message: 'Adicione ao menos um item para confirmar a venda.',
      })
      return
    }
    if (error.status === 422 && error.code === 'SALE_TOTAL_ZERO') {
      setFormAlert({
        message:
          'O total da venda precisa ser maior que zero para gerar a cobrança.',
      })
      return
    }
    if (error.status === 422 && error.code === 'SALE_TOTAL_LIMIT_EXCEEDED') {
      setFormAlert({
        message: 'O total do item ou da venda excede o limite permitido.',
      })
      return
    }
    setFormAlert({
      message:
        'Não foi possível salvar a venda. Verifique sua conexão e tente novamente.',
      retry: true,
    })
  }

  const save = async (values, mode) => {
    setFormAlert(null)
    clearErrors('root')
    try {
      const payload = formToVendaPayload(values, venda?.versao)
      await onSubmit(payload, mode)
    } catch (error) {
      aplicarErroApi(error)
    }
  }

  const onInvalid = (formErrors) => {
    if (formErrors.cliente) {
      document.getElementById('venda-cliente')?.focus()
    }
  }

  const submitSave = handleSubmit((values) => save(values, 'save'), onInvalid)

  const submitConfirm = handleSubmit(async (values) => {
    if (!values.itens.length) {
      setError('root', {
        type: 'manual',
        message: 'Adicione ao menos um item para confirmar a venda.',
      })
      return
    }
    await save(values, 'confirm')
  }, onInvalid)

  const reload = async () => {
    if (!onReload) {
      return
    }
    try {
      await onReload()
      setFormAlert(null)
    } catch {
      setFormAlert({
        message: 'Não foi possível recarregar os dados. Tente novamente.',
        reload: true,
      })
    }
  }

  const addItem = (item) => {
    if (!item) {
      setItemParaAdicionar(null)
      return
    }
    if (fields.length >= 100) {
      return
    }
    append(vendaItemFromCatalogo(item))
    setItemParaAdicionar(null)
    setAddSelectKey((current) => current + 1)
  }

  const requestCancel = () => {
    if (isDirty) {
      setDiscardDialog(true)
    } else {
      onCancel()
    }
  }

  const confirmDelete = async () => {
    setDeleteDialog((current) => ({ ...current, message: '', reload: false }))
    try {
      await onDelete()
    } catch (error) {
      if (!(error instanceof ApiError)) {
        setDeleteDialog((current) => ({
          ...current,
          message: 'Não foi possível excluir o rascunho. Tente novamente.',
        }))
        return
      }
      if (error.status === 403 && error.code === 'ACCESS_DENIED') {
        navigate('/acesso-negado', { replace: true })
        return
      }
      if (error.status === 404 && error.code === 'SALE_NOT_FOUND') {
        navigate('/vendas', {
          replace: true,
          state: { vendaFeedback: 'Esta venda não existe mais.' },
        })
        return
      }
      if (error.status === 422 && error.code === 'SALE_INVALID_STATUS') {
        setDeleteDialog({
          show: true,
          message: 'Esta venda mudou de situação e não pode mais ser excluída.',
          reload: true,
        })
        return
      }
      if (error.status === 422 && error.code === 'COMPANY_NOT_ACTIVE') {
        navigate('/empresa')
        return
      }
      setDeleteDialog((current) => ({
        ...current,
        message:
          'Não foi possível excluir o rascunho. Verifique sua conexão e tente novamente.',
      }))
    }
  }

  const rootMessage = errors.root?.message

  return (
    <>
      <Form noValidate onSubmit={submitSave} aria-busy={pending}>
        {rootMessage && (
          <div id="venda-root-error" tabIndex={-1}>
            <Alert variant="danger" role="alert">
              {rootMessage}
            </Alert>
          </div>
        )}

        {formAlert?.companyInactive && (
          <ErrorAlert>
            Cadastre ou ative a empresa para continuar.{' '}
            <Link to="/empresa">Acessar empresa</Link>
          </ErrorAlert>
        )}

        {formAlert && !formAlert.companyInactive && (
          <ErrorAlert
            onRetry={
              formAlert.reload
                ? reload
                : formAlert.retry
                  ? submitSave
                  : undefined
            }
            retryLabel={
              formAlert.reload ? 'Recarregar dados' : 'Tentar novamente'
            }
          >
            {formAlert.message}
          </ErrorAlert>
        )}

        <fieldset disabled={pending} className="border-0 p-0 m-0">
          <div id="venda-cliente" tabIndex={-1} className="mb-3">
            <Controller
              name="cliente"
              control={control}
              render={({ field }) => (
                <ClienteSelect
                  value={field.value}
                  onChange={field.onChange}
                  invalid={Boolean(errors.cliente)}
                  disabled={pending}
                />
              )}
            />
            {errors.cliente?.message && (
              <div
                className="invalid-feedback d-block"
                role="alert"
                aria-live="polite"
              >
                {errors.cliente.message}
              </div>
            )}
          </div>

          <div className="row g-3 mb-3">
            <Form.Group className="col-12 col-md-4" controlId="venda-data">
              <Form.Label>Data da venda</Form.Label>
              <Form.Control
                type="date"
                isInvalid={Boolean(errors.dataVenda)}
                aria-invalid={Boolean(errors.dataVenda)}
                aria-describedby={
                  errors.dataVenda ? 'venda-data-error' : undefined
                }
                {...register('dataVenda')}
              />
              <Form.Control.Feedback
                id="venda-data-error"
                type="invalid"
                role={errors.dataVenda ? 'alert' : undefined}
              >
                {errors.dataVenda?.message}
              </Form.Control.Feedback>
            </Form.Group>

            <Form.Group
              className="col-12 col-md-8"
              controlId="venda-observacao"
            >
              <Form.Label>Observação</Form.Label>
              <Form.Control
                as="textarea"
                rows={2}
                maxLength={500}
                isInvalid={Boolean(errors.observacao)}
                aria-invalid={Boolean(errors.observacao)}
                aria-describedby={
                  errors.observacao
                    ? 'venda-observacao-error venda-observacao-contador'
                    : 'venda-observacao-contador'
                }
                {...register('observacao')}
              />
              <div className="d-flex justify-content-between">
                <Form.Control.Feedback
                  id="venda-observacao-error"
                  type="invalid"
                  role={errors.observacao ? 'alert' : undefined}
                >
                  {errors.observacao?.message}
                </Form.Control.Feedback>
                <small
                  id="venda-observacao-contador"
                  className="text-body-secondary ms-auto"
                >
                  {watchedObservacao.length}/500
                </small>
              </div>
            </Form.Group>
          </div>

          <div className="mb-3">
            <ItemCatalogoSelect
              key={addSelectKey}
              value={itemParaAdicionar}
              onChange={addItem}
              disabled={pending || fields.length >= 100}
              label="Adicionar item (produto ou serviço)"
            />
            {fields.length >= 100 && (
              <p className="small text-body-secondary mt-1 mb-0">
                A venda atingiu o limite de 100 itens.
              </p>
            )}
          </div>

          <div className="mb-3">
            <div className="d-none d-md-flex row g-2 px-3 pb-2 fw-semibold">
              <div className="col-md-4">Item</div>
              <div className="col-md-2">Quantidade</div>
              <div className="col-md-2">Preço unitário (R$)</div>
              <div className="col-md-2">Total (R$)</div>
              <div className="col-md-2">Ação</div>
            </div>

            {fields.length === 0 && (
              <p className="text-body-secondary mb-0">
                Nenhum item adicionado. Escolha um produto ou serviço acima.
              </p>
            )}

            {fields.map((field, index) => {
              const watched = watchedItens[index]
              const lineTotal = calculateLineTotalCents(
                watched?.quantidade,
                watched?.precoUnitario,
              )
              const itemError = errors.itens?.[index]?.itemCatalogoId?.message
              const quantityError = errors.itens?.[index]?.quantidade?.message
              const priceError = errors.itens?.[index]?.precoUnitario?.message
              const quantityId = `venda-item-${index}-quantidade`
              const priceId = `venda-item-${index}-preco`

              return (
                <div
                  key={field.id}
                  className="venda-item-card border rounded bg-body p-3 mb-3"
                >
                  <div className="row g-3 align-items-start">
                    <div className="col-12 col-md-4">
                      <div className="small text-body-secondary d-md-none">
                        Item
                      </div>
                      <div className="fw-semibold">{field.nome}</div>
                      <div className="small text-body-secondary">
                        {field.codigo || 'Sem código'} ·{' '}
                        {tipoLabel[field.tipo] || field.tipo} · {field.unidade}
                      </div>
                      {itemError && (
                        <div className="invalid-feedback d-block" role="alert">
                          {itemError}
                        </div>
                      )}
                    </div>

                    <div className="col-6 col-md-2">
                      <Form.Label
                        htmlFor={quantityId}
                        className={quantityError ? '' : 'mb-1'}
                      >
                        Quantidade
                      </Form.Label>
                      <Form.Control
                        id={quantityId}
                        type="text"
                        inputMode="decimal"
                        autoComplete="off"
                        maxLength={10}
                        isInvalid={Boolean(quantityError)}
                        aria-invalid={Boolean(quantityError)}
                        aria-describedby={
                          quantityError ? `${quantityId}-error` : undefined
                        }
                        {...register(`itens.${index}.quantidade`)}
                      />
                      <Form.Control.Feedback
                        id={`${quantityId}-error`}
                        type="invalid"
                        role={quantityError ? 'alert' : undefined}
                      >
                        {quantityError}
                      </Form.Control.Feedback>
                    </div>

                    <div className="col-6 col-md-2">
                      <Form.Label
                        htmlFor={priceId}
                        className={priceError ? '' : 'mb-1'}
                      >
                        Preço unitário (R$)
                      </Form.Label>
                      <Controller
                        name={`itens.${index}.precoUnitario`}
                        control={control}
                        render={({ field: priceField }) => (
                          <CurrencyInput
                            id={priceId}
                            inputRef={priceField.ref}
                            name={priceField.name}
                            value={priceField.value || ''}
                            onChange={priceField.onChange}
                            onBlur={priceField.onBlur}
                            invalid={Boolean(priceError)}
                            describedBy={
                              priceError ? `${priceId}-error` : undefined
                            }
                          />
                        )}
                      />
                      <Form.Control.Feedback
                        id={`${priceId}-error`}
                        type="invalid"
                        className={priceError ? 'd-block' : undefined}
                        role={priceError ? 'alert' : undefined}
                      >
                        {priceError}
                      </Form.Control.Feedback>
                    </div>

                    <div className="col-6 col-md-2">
                      <div className="form-label mb-1">Total (R$)</div>
                      <div className="form-control-plaintext fw-semibold">
                        {lineTotal === null ? '—' : formatCents(lineTotal)}
                      </div>
                    </div>

                    <div className="col-6 col-md-2 d-flex align-items-end">
                      <Button
                        type="button"
                        variant="outline-danger"
                        className="w-100"
                        aria-label={`Remover ${field.nome}`}
                        onClick={() => remove(index)}
                        disabled={pending}
                      >
                        Remover
                      </Button>
                    </div>
                  </div>
                </div>
              )
            })}
          </div>

          {errors.itens?.message && (
            <Alert variant="danger" role="alert">
              {errors.itens.message}
            </Alert>
          )}
          {Array.isArray(errors.itens) && errors.itens.root?.message && (
            <Alert variant="danger" role="alert">
              {errors.itens.root.message}
            </Alert>
          )}

          <div
            className="venda-total border rounded bg-body p-3 mb-4 d-flex flex-column flex-sm-row justify-content-between align-items-sm-center gap-2"
            role="status"
            aria-live="polite"
          >
            <span className="fw-semibold">Total da venda:</span>
            <strong className="fs-4">{formatCents(totalCents)}</strong>
          </div>
        </fieldset>

        <div className="d-flex flex-column flex-sm-row flex-wrap gap-2">
          <Button type="submit" variant="primary" disabled={pending}>
            {pending ? 'Salvando...' : 'Salvar rascunho'}
          </Button>
          <Button
            type="button"
            variant="success"
            onClick={submitConfirm}
            disabled={pending}
          >
            Confirmar venda
          </Button>
          {editing && (
            <Button
              type="button"
              variant="outline-danger"
              onClick={() =>
                setDeleteDialog({ show: true, message: '', reload: false })
              }
              disabled={pending || deleting}
            >
              {deleting ? 'Excluindo...' : 'Excluir rascunho'}
            </Button>
          )}
          <Button
            type="button"
            variant="outline-dark"
            onClick={requestCancel}
            disabled={pending || deleting}
          >
            Cancelar
          </Button>
        </div>
      </Form>

      <ConfirmModal
        show={discardDialog}
        title="Descartar alterações?"
        confirmLabel="Descartar e sair"
        onCancel={() => setDiscardDialog(false)}
        onConfirm={() => {
          setDiscardDialog(false)
          onCancel()
        }}
      >
        <p className="mb-0">
          Existem alterações não salvas. Deseja realmente sair desta venda?
        </p>
      </ConfirmModal>

      <ConfirmModal
        show={deleteDialog.show}
        title="Excluir rascunho"
        confirmLabel={deleteDialog.reload ? 'Fechar' : 'Excluir'}
        confirming={deleting}
        onCancel={() =>
          setDeleteDialog({ show: false, message: '', reload: false })
        }
        onConfirm={
          deleteDialog.reload
            ? () => setDeleteDialog({ show: false, message: '', reload: false })
            : confirmDelete
        }
      >
        {deleteDialog.message && (
          <ErrorAlert onRetry={deleteDialog.reload ? reload : undefined}>
            {deleteDialog.message}
          </ErrorAlert>
        )}
        <p className="mb-0">
          Excluir o rascunho desta venda? Esta ação não pode ser desfeita.
        </p>
      </ConfirmModal>
    </>
  )
}

export default VendaForm
