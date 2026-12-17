import { zodResolver } from '@hookform/resolvers/zod'
import { useRef, useState } from 'react'
import { Button, Form } from 'react-bootstrap'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { Link, useNavigate } from 'react-router'
import { decimalToBrlInput } from '../../../shared/lib/currencyFormatting.js'
import { ApiError } from '../../../shared/lib/http.js'
import { CurrencyInput } from '../../../shared/ui/CurrencyInput.jsx'
import { ErrorAlert } from '../../../shared/ui/ErrorAlert.jsx'
import { useBuscaCategorias } from '../hooks/useCatalogo.js'
import { itemCatalogoSchema } from '../schemas.js'

function defaultUnit(tipo) {
  return tipo === 'SERVICO' ? 'H' : 'UN'
}

function toFormValues(item) {
  return {
    tipo: item?.tipo || 'PRODUTO',
    codigo: item?.codigo || '',
    nome: item?.nome || '',
    descricao: item?.descricao || '',
    unidade: item?.unidade || defaultUnit(item?.tipo || 'PRODUTO'),
    preco: item?.preco ? decimalToBrlInput(item.preco) : '',
    categoriaId: item?.categoria?.id || '',
  }
}

function resolveApiError(error) {
  if (!(error instanceof ApiError)) {
    throw error
  }

  if (error.status === 409 && error.code === 'ITEM_CODE_DUPLICATE') {
    return {
      fieldErrors: [
        { field: 'codigo', message: 'Já existe um item com este código.' },
      ],
    }
  }

  if (error.status === 409 && error.code === 'VERSION_CONFLICT') {
    return {
      message: 'Os dados do item foram alterados por outra operação.',
      reload: true,
    }
  }

  if (error.status === 422 && error.code === 'CATEGORY_INVALID') {
    return {
      fieldErrors: [
        { field: 'categoriaId', message: 'Selecione uma categoria ativa.' },
      ],
      reloadCategories: true,
    }
  }

  if (error.status === 422 && error.code === 'ITEM_TYPE_IMMUTABLE') {
    return { message: 'O tipo do item não pode ser alterado depois de criado.' }
  }

  if (error.status === 422 && error.code === 'COMPANY_NOT_ACTIVE') {
    return { companyInactive: true }
  }

  if (error.status === 403 && error.code === 'ACCESS_DENIED') {
    return { forbidden: true }
  }

  if (error.status === 400 && error.code === 'VALIDATION_ERROR') {
    return {
      fieldErrors: error.errors.filter(
        (item) =>
          typeof item.field === 'string' && typeof item.message === 'string',
      ),
    }
  }

  return {
    message:
      'Não foi possível salvar o item. Verifique sua conexão e tente novamente.',
    retry: true,
  }
}

function ItemCatalogoForm({
  item = null,
  submitLabel,
  pending = false,
  onSubmit,
  onCancel,
  onReload,
}) {
  const navigate = useNavigate()
  const [formAlert, setFormAlert] = useState(null)
  const unitTouched = useRef(false)
  const categoriesQuery = useBuscaCategorias('', {
    situacao: 'TODOS',
    size: 100,
  })
  const {
    control,
    register,
    handleSubmit,
    setError,
    setFocus,
    setValue,
    reset,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(itemCatalogoSchema),
    defaultValues: toFormValues(item),
    mode: 'onSubmit',
    reValidateMode: 'onChange',
  })
  const tipo = useWatch({ control, name: 'tipo' })
  const descricao = useWatch({ control, name: 'descricao' }) || ''
  const categories = categoriesQuery.data?.content || []
  const activeCategories = categories.filter((category) => category.ativo)
  const currentCategoryIsListed = activeCategories.some(
    (category) => category.id === item?.categoria?.id,
  )

  const changeTipo = (nextTipo) => {
    setValue('tipo', nextTipo, { shouldDirty: true, shouldValidate: true })
    if (!unitTouched.current) {
      setValue('unidade', defaultUnit(nextTipo), {
        shouldDirty: true,
        shouldValidate: true,
      })
    }
  }

  const save = async (values) => {
    setFormAlert(null)
    try {
      await onSubmit(values)
    } catch (error) {
      const result = resolveApiError(error)
      if (result.forbidden) {
        navigate('/acesso-negado', { replace: true })
        return
      }

      if (result.reloadCategories) {
        await categoriesQuery.refetch()
      }

      if (result.fieldErrors?.length) {
        let firstField = null
        for (const fieldError of result.fieldErrors) {
          if (
            [
              'tipo',
              'codigo',
              'nome',
              'descricao',
              'unidade',
              'preco',
              'categoriaId',
            ].includes(fieldError.field)
          ) {
            setError(fieldError.field, {
              type: 'server',
              message: fieldError.message,
            })
            firstField ||= fieldError.field
          }
        }
        if (firstField) {
          setFocus(firstField)
        } else {
          setFormAlert({
            message: 'Revise os dados informados e tente novamente.',
          })
        }
        return
      }

      setFormAlert(result)
    }
  }

  const reload = async () => {
    try {
      const freshItem = await onReload()
      if (freshItem) {
        reset(toFormValues(freshItem))
        unitTouched.current = false
        setFormAlert(null)
      }
    } catch {
      setFormAlert({
        message: 'Não foi possível recarregar os dados. Tente novamente.',
        retryReload: true,
      })
    }
  }

  return (
    <Form noValidate onSubmit={handleSubmit(save)} aria-busy={pending}>
      {formAlert?.companyInactive && (
        <ErrorAlert>
          Cadastre ou ative a empresa para continuar.{' '}
          <Link to="/empresa">Acessar empresa</Link>
        </ErrorAlert>
      )}
      {formAlert && !formAlert.companyInactive && (
        <ErrorAlert
          onRetry={
            formAlert.reload || formAlert.retryReload
              ? reload
              : formAlert.retry
                ? handleSubmit(save)
                : undefined
          }
          retryLabel={
            formAlert.reload ? 'Recarregar dados' : 'Tentar novamente'
          }
        >
          {formAlert.message}
        </ErrorAlert>
      )}

      {categoriesQuery.isError && (
        <ErrorAlert onRetry={() => categoriesQuery.refetch()}>
          Não foi possível carregar as categorias.
        </ErrorAlert>
      )}

      <fieldset disabled={pending} className="border-0 p-0 m-0">
        <Form.Group className="mb-3">
          <Form.Label>Tipo</Form.Label>
          <div
            role="radiogroup"
            aria-describedby={errors.tipo ? 'item-tipo-error' : undefined}
          >
            <Form.Check
              type="radio"
              id="item-tipo-produto"
              name="tipo"
              label="Produto"
              value="PRODUTO"
              checked={tipo === 'PRODUTO'}
              onChange={() => changeTipo('PRODUTO')}
              disabled={Boolean(item)}
              isInvalid={Boolean(errors.tipo)}
              aria-invalid={Boolean(errors.tipo)}
            />
            <Form.Check
              type="radio"
              id="item-tipo-servico"
              name="tipo"
              label="Serviço"
              value="SERVICO"
              checked={tipo === 'SERVICO'}
              onChange={() => changeTipo('SERVICO')}
              disabled={Boolean(item)}
              isInvalid={Boolean(errors.tipo)}
              aria-invalid={Boolean(errors.tipo)}
            />
          </div>
          <div
            id="item-tipo-error"
            className="invalid-feedback d-block"
            role={errors.tipo ? 'alert' : undefined}
          >
            {errors.tipo?.message}
          </div>
        </Form.Group>

        <Form.Group className="mb-3" controlId="item-codigo">
          <Form.Label>Código</Form.Label>
          <Form.Control
            type="text"
            maxLength={40}
            isInvalid={Boolean(errors.codigo)}
            aria-invalid={Boolean(errors.codigo)}
            aria-describedby={errors.codigo ? 'item-codigo-error' : undefined}
            {...register('codigo')}
          />
          <Form.Control.Feedback
            id="item-codigo-error"
            type="invalid"
            role={errors.codigo ? 'alert' : undefined}
          >
            {errors.codigo?.message}
          </Form.Control.Feedback>
        </Form.Group>

        <Form.Group className="mb-3" controlId="item-nome">
          <Form.Label>Nome</Form.Label>
          <Form.Control
            type="text"
            autoComplete="off"
            maxLength={150}
            isInvalid={Boolean(errors.nome)}
            aria-invalid={Boolean(errors.nome)}
            aria-describedby={errors.nome ? 'item-nome-error' : undefined}
            {...register('nome')}
          />
          <Form.Control.Feedback
            id="item-nome-error"
            type="invalid"
            role={errors.nome ? 'alert' : undefined}
          >
            {errors.nome?.message}
          </Form.Control.Feedback>
        </Form.Group>

        <Form.Group className="mb-3" controlId="item-descricao">
          <Form.Label>Descrição</Form.Label>
          <Form.Control
            as="textarea"
            rows={3}
            maxLength={500}
            isInvalid={Boolean(errors.descricao)}
            aria-invalid={Boolean(errors.descricao)}
            aria-describedby={
              errors.descricao
                ? 'item-descricao-error item-descricao-contador'
                : 'item-descricao-contador'
            }
            {...register('descricao')}
          />
          <div className="d-flex justify-content-between">
            <Form.Control.Feedback
              id="item-descricao-error"
              type="invalid"
              role={errors.descricao ? 'alert' : undefined}
            >
              {errors.descricao?.message}
            </Form.Control.Feedback>
            <small id="item-descricao-contador" className="text-body-secondary">
              {descricao.length}/500
            </small>
          </div>
        </Form.Group>

        <Form.Group className="mb-3" controlId="item-categoria">
          <Form.Label>Categoria</Form.Label>
          <Form.Select
            isInvalid={Boolean(errors.categoriaId)}
            aria-invalid={Boolean(errors.categoriaId)}
            aria-describedby={
              errors.categoriaId ? 'item-categoria-error' : undefined
            }
            {...register('categoriaId')}
            disabled={categoriesQuery.isPending}
          >
            <option value="">Sem categoria</option>
            {item?.categoria && !currentCategoryIsListed && (
              <option value={item.categoria.id}>{item.categoria.nome}</option>
            )}
            {activeCategories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.nome}
              </option>
            ))}
          </Form.Select>
          <Form.Control.Feedback
            id="item-categoria-error"
            type="invalid"
            role={errors.categoriaId ? 'alert' : undefined}
          >
            {errors.categoriaId?.message}
          </Form.Control.Feedback>
        </Form.Group>

        <div className="row">
          <Form.Group className="col-12 col-md-4 mb-3" controlId="item-unidade">
            <Form.Label>Unidade</Form.Label>
            <Controller
              name="unidade"
              control={control}
              render={({ field }) => (
                <Form.Control
                  {...field}
                  type="text"
                  maxLength={6}
                  value={field.value || ''}
                  onChange={(event) => {
                    unitTouched.current = true
                    field.onChange(event.target.value.toUpperCase())
                  }}
                  isInvalid={Boolean(errors.unidade)}
                  aria-invalid={Boolean(errors.unidade)}
                  aria-describedby={
                    errors.unidade ? 'item-unidade-error' : undefined
                  }
                />
              )}
            />
            <Form.Control.Feedback
              id="item-unidade-error"
              type="invalid"
              role={errors.unidade ? 'alert' : undefined}
            >
              {errors.unidade?.message}
            </Form.Control.Feedback>
          </Form.Group>

          <Form.Group className="col-12 col-md-8 mb-4" controlId="item-preco">
            <Form.Label>Preço</Form.Label>
            <Controller
              name="preco"
              control={control}
              render={({ field }) => (
                <CurrencyInput
                  id="item-preco"
                  inputRef={field.ref}
                  name={field.name}
                  value={field.value || ''}
                  onChange={field.onChange}
                  onBlur={field.onBlur}
                  invalid={Boolean(errors.preco)}
                  describedBy={errors.preco ? 'item-preco-error' : undefined}
                />
              )}
            />
            <Form.Control.Feedback
              id="item-preco-error"
              type="invalid"
              className={errors.preco ? 'd-block' : undefined}
              role={errors.preco ? 'alert' : undefined}
            >
              {errors.preco?.message}
            </Form.Control.Feedback>
          </Form.Group>
        </div>
      </fieldset>

      <div className="d-flex flex-column flex-sm-row gap-2">
        <Button type="submit" variant="primary" disabled={pending}>
          {pending ? 'Salvando...' : submitLabel}
        </Button>
        {onCancel && (
          <Button
            type="button"
            variant="outline-dark"
            onClick={onCancel}
            disabled={pending}
          >
            Cancelar
          </Button>
        )}
      </div>
    </Form>
  )
}

export default ItemCatalogoForm
