export function todayInTimeZone(timeZone) {
  const formatter = new Intl.DateTimeFormat('en-CA', {
    timeZone: timeZone || 'America/Sao_Paulo',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  })
  return formatter.format(new Date())
}

export function formatDateBr(value) {
  if (!value) {
    return '—'
  }
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(value))
  if (!match) {
    return value
  }
  return `${match[3]}/${match[2]}/${match[1]}`
}

export function formatDateTimeInTimeZone(value, timeZone) {
  if (!value) {
    return '—'
  }
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone: timeZone || 'America/Sao_Paulo',
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(new Date(value))
}
