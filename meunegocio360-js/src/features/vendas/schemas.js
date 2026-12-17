import { z } from 'zod'
import { decimalToBrlInput } from '../../shared/lib/currencyFormatting.js'
import {
  MAX_SALE_CENTS,
  calculateLineTotalCents,
  centsToDecimal,
  parsePriceInput,
  quantityApiToInput,
  quantityInputToApi,
  sumLineTotalsCents,
} from '../../shared/lib/money.js'

const ITEM_LIMIT_MESSAGE =
  'O total do item ou da venda excede o limite permitido.'

const vendaItemSchema = z
  .object({
    itemCatalogoId: z.string().min(1, 'Selecione um item.'),
    codigo: z.string().nullable().optional(),
    nome: z.string(),
    tipo: z.string(),
    unidade: z.string(),
    quantidade: z.string().superRefine((value, context) => {
      if (quantityInputToApi(value) === null) {
        context.addIssue({
          code: 'custom',
          message: 'Informe uma quantidade maior que zero.',
        })
      }
    }),
    precoUnitario: z.string().superRefine((value, context) => {
      const price = parsePriceInput(value)
      if (price.error === 'required') {
        context.addIssue({ code: 'custom', message: 'Informe o preço.' })
      } else if (price.error === 'negative') {
        context.addIssue({
          code: 'custom',
          message: 'O preço não pode ser negativo.',
        })
      } else if (price.error === 'max') {
        context.addIssue({
          code: 'custom',
          message: 'O preço máximo é R$ 9.999.999.999,99.',
        })
      } else if (price.error === 'invalid') {
        context.addIssue({
          code: 'custom',
          message: 'Informe um preço válido com até 2 casas decimais.',
        })
      }
    }),
  })
  .superRefine((item, context) => {
    const total = calculateLineTotalCents(item.quantidade, item.precoUnitario)
    if (total !== null && total > MAX_SALE_CENTS) {
      context.addIssue({
        code: 'custom',
        path: ['quantidade'],
        message: ITEM_LIMIT_MESSAGE,
      })
    }
  })

export const vendaSchema = z
  .object({
    cliente: z
      .object({
        id: z.string(),
        nome: z.string(),
        documento: z.string(),
      })
      .nullable()
      .refine((cliente) => Boolean(cliente?.id), 'Selecione o cliente.'),
    dataVenda: z
      .string()
      .regex(/^\d{4}-\d{2}-\d{2}$/, 'Informe a data da venda.'),
    observacao: z
      .string()
      .max(500, 'A observação deve ter no máximo 500 caracteres.'),
    itens: z
      .array(vendaItemSchema)
      .max(100, 'A venda pode ter no máximo 100 itens.'),
  })
  .superRefine((venda, context) => {
    if (sumLineTotalsCents(venda.itens) > MAX_SALE_CENTS) {
      context.addIssue({
        code: 'custom',
        path: ['itens'],
        message: ITEM_LIMIT_MESSAGE,
      })
    }
  })

export function defaultVendaFormValues(dataVenda) {
  return {
    cliente: null,
    dataVenda,
    observacao: '',
    itens: [],
  }
}

export function vendaToFormValues(venda) {
  return {
    cliente: venda.cliente
      ? {
          id: venda.cliente.id,
          nome: venda.cliente.nome || '',
          documento: venda.cliente.documento || '',
        }
      : null,
    dataVenda: venda.dataVenda,
    observacao: venda.observacao || '',
    itens: (venda.itens || []).map((item) => ({
      itemCatalogoId: item.itemCatalogoId,
      codigo: item.codigo,
      nome: item.nome,
      tipo: item.tipo,
      unidade: item.unidade,
      quantidade: quantityApiToInput(item.quantidade),
      precoUnitario: decimalToBrlInput(item.precoUnitario),
    })),
  }
}

export function vendaItemFromCatalogo(item) {
  return {
    itemCatalogoId: item.id,
    codigo: item.codigo,
    nome: item.nome,
    tipo: item.tipo,
    unidade: item.unidade,
    quantidade: '1',
    precoUnitario: decimalToBrlInput(item.preco),
  }
}

export function formToVendaPayload(values, versao) {
  const payload = {
    clienteId: values.cliente?.id,
    dataVenda: values.dataVenda,
    observacao: values.observacao.trim() || null,
    itens: values.itens.map((item) => {
      const price = parsePriceInput(item.precoUnitario)
      return {
        itemCatalogoId: item.itemCatalogoId,
        quantidade: quantityInputToApi(item.quantidade),
        precoUnitario:
          price.cents === null ? null : centsToDecimal(price.cents),
      }
    }),
  }
  if (versao !== undefined) {
    payload.versao = versao
  }
  return payload
}
