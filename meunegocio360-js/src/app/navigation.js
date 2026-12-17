import {
  ACCESS_PROFILES,
  ALL_ACCESS_PROFILES,
} from '../shared/lib/accessProfiles.js'

export const navigationItems = Object.freeze([
  {
    label: 'Início',
    to: '/',
    profiles: ALL_ACCESS_PROFILES,
  },
  {
    label: 'Catálogo',
    to: '/catalogo',
    profiles: [ACCESS_PROFILES.ADMIN, ACCESS_PROFILES.COMMERCIAL_OPERATOR],
  },
  {
    label: 'Clientes',
    to: '/clientes',
    profiles: [ACCESS_PROFILES.ADMIN, ACCESS_PROFILES.COMMERCIAL_OPERATOR],
  },
  {
    label: 'Vendas',
    to: '/vendas',
    profiles: [ACCESS_PROFILES.ADMIN, ACCESS_PROFILES.COMMERCIAL_OPERATOR],
  },
  {
    label: 'Fornecedores',
    to: '/fornecedores',
    profiles: [ACCESS_PROFILES.ADMIN, ACCESS_PROFILES.FINANCIAL_OPERATOR],
  },
  {
    label: 'Empresa',
    to: '/empresa',
    profiles: ALL_ACCESS_PROFILES,
  },
  {
    label: 'Cadastrar empresa',
    to: '/empresa/cadastro',
    profiles: [ACCESS_PROFILES.ADMIN],
    requiresNoCompany: true,
  },
])

export function getNavigationItems(profile, companyStatus) {
  if (companyStatus === 'ausente') {
    return navigationItems.filter(
      (item) => item.requiresNoCompany && item.profiles.includes(profile),
    )
  }

  if (companyStatus !== 'ativa') {
    return []
  }

  return navigationItems.filter(
    (item) => !item.requiresNoCompany && item.profiles.includes(profile),
  )
}
