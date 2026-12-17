import { useCallback, useEffect, useState } from 'react'
import { useSearchParams } from 'react-router'

const VALID_STATUS = new Set(['TODAS', 'RASCUNHO', 'CONFIRMADA', 'CANCELADA'])
const UUID_PATTERN =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/
const SEARCH_DEBOUNCE_MS = 400

export function useVendasUrlFilters() {
  const [searchParams, setSearchParams] = useSearchParams()
  const appliedQuery = searchParams.get('q') || ''
  const rawStatus = searchParams.get('status')
  const status = VALID_STATUS.has(rawStatus) ? rawStatus : 'TODAS'
  const rawClienteId = searchParams.get('clienteId') || ''
  const clienteId = UUID_PATTERN.test(rawClienteId) ? rawClienteId : ''
  const rawDe = searchParams.get('de') || ''
  const de = DATE_PATTERN.test(rawDe) ? rawDe : ''
  const rawAte = searchParams.get('ate') || ''
  const ate = DATE_PATTERN.test(rawAte) ? rawAte : ''
  const rawPage = searchParams.get('page')
  const parsedPage = Number(rawPage)
  const page =
    rawPage !== null && Number.isInteger(parsedPage) && parsedPage >= 0
      ? parsedPage
      : 0
  const [queryDraft, setQueryDraft] = useState({
    source: appliedQuery,
    value: appliedQuery,
  })
  const query =
    queryDraft.source === appliedQuery ? queryDraft.value : appliedQuery

  useEffect(() => {
    const next = new URLSearchParams(searchParams)
    let changed = false

    if (!next.has('q')) {
      next.set('q', '')
      changed = true
    }
    if (!VALID_STATUS.has(next.get('status'))) {
      next.set('status', 'TODAS')
      changed = true
    }
    if (rawPage === null || !Number.isInteger(parsedPage) || parsedPage < 0) {
      next.set('page', '0')
      changed = true
    }
    if (rawClienteId && !UUID_PATTERN.test(rawClienteId)) {
      next.delete('clienteId')
      changed = true
    }
    if (rawDe && !DATE_PATTERN.test(rawDe)) {
      next.delete('de')
      changed = true
    }
    if (rawAte && !DATE_PATTERN.test(rawAte)) {
      next.delete('ate')
      changed = true
    }
    if (changed) {
      setSearchParams(next, { replace: true })
    }
  }, [
    parsedPage,
    rawAte,
    rawClienteId,
    rawDe,
    rawPage,
    searchParams,
    setSearchParams,
  ])

  useEffect(() => {
    const normalized = query.trim()
    if (normalized === appliedQuery) {
      return undefined
    }
    const timeoutId = window.setTimeout(() => {
      setSearchParams(
        (current) => {
          const next = new URLSearchParams(current)
          next.set('q', normalized)
          next.set('page', '0')
          return next
        },
        { replace: true },
      )
    }, SEARCH_DEBOUNCE_MS)
    return () => window.clearTimeout(timeoutId)
  }, [appliedQuery, query, setSearchParams])

  const updateFilter = useCallback(
    (update) => {
      const normalizedQuery = query.trim()
      setQueryDraft({ source: appliedQuery, value: normalizedQuery })
      setSearchParams(
        (current) => {
          const next = new URLSearchParams(current)
          next.set('q', normalizedQuery)
          next.set('page', '0')
          update(next)
          return next
        },
        { replace: true },
      )
    },
    [appliedQuery, query, setSearchParams],
  )

  const setStatus = useCallback(
    (nextStatus) => {
      if (!VALID_STATUS.has(nextStatus)) {
        return
      }
      updateFilter((next) => next.set('status', nextStatus))
    },
    [updateFilter],
  )

  const setClienteId = useCallback(
    (nextClienteId) =>
      updateFilter((next) => {
        if (UUID_PATTERN.test(nextClienteId)) {
          next.set('clienteId', nextClienteId)
        } else {
          next.delete('clienteId')
        }
      }),
    [updateFilter],
  )

  const setDe = useCallback(
    (nextDe) =>
      updateFilter((next) => {
        if (DATE_PATTERN.test(nextDe)) {
          next.set('de', nextDe)
        } else {
          next.delete('de')
        }
      }),
    [updateFilter],
  )

  const setAte = useCallback(
    (nextAte) =>
      updateFilter((next) => {
        if (DATE_PATTERN.test(nextAte)) {
          next.set('ate', nextAte)
        } else {
          next.delete('ate')
        }
      }),
    [updateFilter],
  )

  const setPage = useCallback(
    (nextPage) => {
      if (!Number.isInteger(nextPage) || nextPage < 0) {
        return
      }
      const normalizedQuery = query.trim()
      setQueryDraft({ source: appliedQuery, value: normalizedQuery })
      setSearchParams(
        (current) => {
          const next = new URLSearchParams(current)
          next.set('q', normalizedQuery)
          next.set('status', status)
          next.set('page', String(nextPage))
          return next
        },
        { replace: true },
      )
    },
    [appliedQuery, query, setSearchParams, status],
  )

  const clearFilters = useCallback(() => {
    setQueryDraft({ source: appliedQuery, value: '' })
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current)
        next.set('q', '')
        next.set('status', 'TODAS')
        next.set('page', '0')
        next.delete('clienteId')
        next.delete('de')
        next.delete('ate')
        return next
      },
      { replace: true },
    )
  }, [appliedQuery, setSearchParams])

  return {
    query,
    appliedQuery,
    status,
    clienteId,
    de,
    ate,
    page,
    setQuery: (value) => setQueryDraft({ source: appliedQuery, value }),
    setStatus,
    setClienteId,
    setDe,
    setAte,
    setPage,
    clearFilters,
    hasFilters:
      Boolean(query.trim()) ||
      status !== 'TODAS' ||
      clienteId !== '' ||
      de !== '' ||
      ate !== '',
  }
}
