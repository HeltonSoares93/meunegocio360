import { Badge } from 'react-bootstrap'

const STATUS = {
  RASCUNHO: { label: 'Rascunho', bg: 'secondary' },
  CONFIRMADA: { label: 'Confirmada', bg: 'success' },
  CANCELADA: { label: 'Cancelada', bg: 'danger' },
}

export function VendaStatusBadge({ status }) {
  const config = STATUS[status] || { label: status, bg: 'secondary' }
  return <Badge bg={config.bg}>{config.label}</Badge>
}
