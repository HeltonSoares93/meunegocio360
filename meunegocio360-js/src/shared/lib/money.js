import {
  brlInputToDecimal,
  decimalToBrlInput,
  formatBrlCurrency,
} from './currencyFormatting.js'

export const MAX_PRICE_CENTS = 999999999999n
export const MAX_QUANTITY_THOUSANDTHS = 999999999n
export const MAX_SALE_CENTS = 999999999999n

export function parseQuantityToThousandths(value) {
  const raw = String(value ?? '')
    .trim()
    .replace(',', '.')
  if (!/^\d{1,6}(?:\.\d{1,3})?$/.test(raw)) {
    return null
  }

  const [integer, fraction = ''] = raw.split('.')
  const amount =
    BigInt(integer) * 1000n + BigInt(fraction.padEnd(3, '0') || '0')
  if (amount <= 0n || amount > MAX_QUANTITY_THOUSANDTHS) {
    return null
  }
  return amount
}

export function quantityInputToApi(value) {
  const amount = parseQuantityToThousandths(value)
  if (amount === null) {
    return null
  }
  const integer = amount / 1000n
  const fraction = (amount % 1000n).toString().padStart(3, '0')
  return `${integer}.${fraction}`
}

export function quantityApiToInput(value) {
  const match = /^(\d+)(?:\.(\d{1,3}))?$/.exec(String(value ?? '').trim())
  if (!match) {
    return ''
  }
  const fraction = (match[2] || '').replace(/0+$/, '')
  return fraction ? `${match[1]},${fraction}` : match[1]
}

export function parsePriceInput(value) {
  const raw = String(value ?? '').trim()
  if (!raw) {
    return { cents: null, error: 'required' }
  }
  if (raw.startsWith('-')) {
    return { cents: null, error: 'negative' }
  }
  const decimal = brlInputToDecimal(raw)
  if (!decimal || !/^\d+\.\d{2}$/.test(decimal)) {
    return { cents: null, error: 'invalid' }
  }
  const [integer, fraction] = decimal.split('.')
  const normalizedInteger = integer.replace(/^0+(?=\d)/, '') || '0'
  if (normalizedInteger.length > 10) {
    return { cents: null, error: 'max' }
  }
  const cents = BigInt(normalizedInteger) * 100n + BigInt(fraction)
  if (cents > MAX_PRICE_CENTS) {
    return { cents: null, error: 'max' }
  }
  return { cents, error: null }
}

export function centsToDecimal(cents) {
  const value = BigInt(cents)
  const sign = value < 0n ? '-' : ''
  const absolute = value < 0n ? -value : value
  const integer = absolute / 100n
  const fraction = (absolute % 100n).toString().padStart(2, '0')
  return `${sign}${integer}.${fraction}`
}

export function centsToBrlInput(cents) {
  if (cents === null || cents === undefined) {
    return ''
  }
  return decimalToBrlInput(centsToDecimal(cents))
}

export function formatCents(cents) {
  if (cents === null || cents === undefined) {
    return ''
  }
  return formatBrlCurrency(centsToDecimal(cents))
}

export function calculateLineTotalCents(quantityInput, priceInput) {
  const quantity = parseQuantityToThousandths(quantityInput)
  const price = parsePriceInput(priceInput)
  if (quantity === null || price.cents === null) {
    return null
  }
  const product = quantity * price.cents
  let total = product / 1000n
  const remainder = product % 1000n
  if (remainder * 2n >= 1000n) {
    total += 1n
  }
  return total
}

export function sumLineTotalsCents(items) {
  return (items || []).reduce((total, item) => {
    const line = calculateLineTotalCents(item?.quantidade, item?.precoUnitario)
    return line === null ? total : total + line
  }, 0n)
}
