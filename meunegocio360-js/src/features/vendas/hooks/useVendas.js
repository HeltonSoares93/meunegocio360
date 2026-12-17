import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  cancelarVenda,
  confirmarVenda,
  createVenda,
  deleteVenda,
  getVenda,
  listVendas,
  updateVenda,
  vendasQueryKeys,
} from '../api/vendasApi.js'

export function useBuscaVendas(
  {
    q = '',
    status = 'TODAS',
    clienteId,
    de,
    ate,
    page = 0,
    size = 20,
    sort = 'dataVenda,desc',
  } = {},
  { enabled = true } = {},
) {
  const params = {
    q: q.trim(),
    status,
    clienteId,
    de,
    ate,
    page,
    size,
    sort,
  }
  return useQuery({
    queryKey: vendasQueryKeys.list(params),
    queryFn: ({ signal }) => listVendas({ ...params, signal }),
    enabled,
  })
}

export function useVenda(id) {
  return useQuery({
    queryKey: vendasQueryKeys.detail(id),
    queryFn: ({ signal }) => getVenda(id, signal),
    enabled: Boolean(id),
  })
}

export function useVendaActions() {
  const queryClient = useQueryClient()
  const invalidateLists = () =>
    queryClient.invalidateQueries({ queryKey: vendasQueryKeys.lists })
  const updateDetail = (venda) => {
    queryClient.setQueryData(vendasQueryKeys.detail(venda.id), venda)
    return invalidateLists()
  }

  const create = useMutation({
    mutationFn: createVenda,
    onSuccess: updateDetail,
  })
  const update = useMutation({
    mutationFn: updateVenda,
    onSuccess: updateDetail,
  })
  const remove = useMutation({
    mutationFn: deleteVenda,
    onSuccess: (_data, id) => {
      queryClient.removeQueries({ queryKey: vendasQueryKeys.detail(id) })
      return invalidateLists()
    },
  })
  const confirm = useMutation({
    mutationFn: confirmarVenda,
    onSuccess: updateDetail,
  })
  const cancel = useMutation({
    mutationFn: cancelarVenda,
    onSuccess: updateDetail,
  })

  return {
    cadastrar: create.mutateAsync,
    atualizar: update.mutateAsync,
    excluir: remove.mutateAsync,
    confirmar: confirm.mutateAsync,
    cancelar: cancel.mutateAsync,
    salvando: create.isPending || update.isPending,
    excluindo: remove.isPending,
    confirmando: confirm.isPending,
    cancelando: cancel.isPending,
  }
}
