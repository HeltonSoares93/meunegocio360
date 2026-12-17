import { apiRequest } from '../../../shared/lib/http.js'

export const vendasQueryKeys = {
  lists: ['vendas', 'lista'],
  list: ({ q, status, clienteId, de, ate, page, size, sort }) => [
    ...vendasQueryKeys.lists,
    q,
    status,
    clienteId,
    de,
    ate,
    page,
    size,
    sort,
  ],
  detail: (id) => ['vendas', 'detalhe', id],
}

function queryString({
  q = '',
  status = 'TODAS',
  clienteId,
  de,
  ate,
  page = 0,
  size = 20,
  sort = 'dataVenda,desc',
} = {}) {
  const params = new URLSearchParams({
    q,
    status,
    page: String(page),
    size: String(size),
    sort,
  })
  if (clienteId) {
    params.set('clienteId', clienteId)
  }
  if (de) {
    params.set('de', de)
  }
  if (ate) {
    params.set('ate', ate)
  }
  return params
}

export function listVendas(options = {}) {
  const { signal, ...filters } = options
  return apiRequest(`/vendas?${queryString(filters)}`, { signal })
}

export function getVenda(id, signal) {
  return apiRequest(`/vendas/${id}`, { signal })
}

export function createVenda(data) {
  return apiRequest('/vendas', { method: 'POST', body: data })
}

export function updateVenda({ id, ...data }) {
  return apiRequest(`/vendas/${id}`, { method: 'PUT', body: data })
}

export function deleteVenda(id) {
  return apiRequest(`/vendas/${id}`, { method: 'DELETE' })
}

export function confirmarVenda({ id, ...data }) {
  return apiRequest(`/vendas/${id}/confirmacao`, { method: 'POST', body: data })
}

export function cancelarVenda({ id, ...data }) {
  return apiRequest(`/vendas/${id}/cancelamento`, {
    method: 'POST',
    body: data,
  })
}
