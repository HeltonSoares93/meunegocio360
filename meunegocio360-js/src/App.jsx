import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { lazy, Suspense } from 'react'
import { BrowserRouter, Outlet, Route, Routes } from 'react-router'
import { AuthProvider, RequireAuth, useAuth } from './features/auth'
import {
  AccessDeniedPage,
  EmpresaProvider,
  RequireEmpresa,
  RequireRole,
} from './features/empresa'
import { ACCESS_PROFILES } from './shared/lib/accessProfiles.js'
import { LoadingPage } from './shared/ui/LoadingPage.jsx'

const LoginPage = lazy(() => import('./features/auth/pages/LoginPage.jsx'))
const HomePage = lazy(() => import('./features/home/pages/HomePage.jsx'))
const NotFoundPage = lazy(() => import('./shared/ui/NotFoundPage.jsx'))
const AppLayout = lazy(() => import('./app/AppLayout.jsx'))
const EmpresaPage = lazy(
  () => import('./features/empresa/pages/EmpresaPage.jsx'),
)
const EmpresaCadastroPage = lazy(
  () => import('./features/empresa/pages/EmpresaCadastroPage.jsx'),
)
const ClientesPage = lazy(
  () => import('./features/clientes/pages/ClientesPage.jsx'),
)
const ClienteFormPage = lazy(
  () => import('./features/clientes/pages/ClienteFormPage.jsx'),
)
const ClienteSelectDevPage = lazy(
  () => import('./features/clientes/pages/ClienteSelectDevPage.jsx'),
)
const FornecedoresPage = lazy(
  () => import('./features/fornecedores/pages/FornecedoresPage.jsx'),
)
const FornecedorFormPage = lazy(
  () => import('./features/fornecedores/pages/FornecedorFormPage.jsx'),
)
const FornecedorSelectDevPage = lazy(
  () => import('./features/fornecedores/pages/FornecedorSelectDevPage.jsx'),
)
const CatalogoPage = lazy(
  () => import('./features/catalogo/pages/CatalogoPage.jsx'),
)
const ItemCatalogoFormPage = lazy(
  () => import('./features/catalogo/pages/ItemCatalogoFormPage.jsx'),
)
const CategoriasPage = lazy(
  () => import('./features/catalogo/pages/CategoriasPage.jsx'),
)
const ItemCatalogoSelectDevPage = lazy(
  () => import('./features/catalogo/pages/ItemCatalogoSelectDevPage.jsx'),
)
const VendasPage = lazy(() => import('./features/vendas/pages/VendasPage.jsx'))
const VendaFormPage = lazy(
  () => import('./features/vendas/pages/VendaFormPage.jsx'),
)
const VendaPage = lazy(() => import('./features/vendas/pages/VendaPage.jsx'))

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: false,
      refetchOnWindowFocus: false,
    },
  },
})

function AuthenticatedRoutes() {
  const { status, retryRestore } = useAuth()

  if (status === 'loading') {
    return <LoadingPage message="Verificando sua sessão..." />
  }

  if (status === 'unavailable') {
    return (
      <main className="container auth-shell d-flex align-items-center justify-content-center py-4">
        <section
          className="card auth-card shadow-sm"
          aria-labelledby="restore-error-title"
        >
          <div className="card-body p-4 p-md-5 text-center">
            <h1 id="restore-error-title" className="h2 mb-3">
              Não foi possível conectar
            </h1>
            <p className="mb-4">
              Não foi possível verificar sua sessão. Tente novamente.
            </p>
            <button
              type="button"
              className="btn btn-primary w-100"
              onClick={retryRestore}
            >
              Tentar novamente
            </button>
          </div>
        </section>
      </main>
    )
  }

  return (
    <Suspense fallback={<LoadingPage message="Carregando..." />}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route
          element={
            <RequireAuth>
              <EmpresaProvider>
                <AppLayout />
              </EmpresaProvider>
            </RequireAuth>
          }
        >
          <Route
            path="/"
            element={
              <RequireEmpresa>
                <HomePage />
              </RequireEmpresa>
            }
          />
          <Route
            path="/empresa/cadastro"
            element={
              <RequireRole roles={[ACCESS_PROFILES.ADMIN]}>
                <RequireEmpresa>
                  <EmpresaCadastroPage />
                </RequireEmpresa>
              </RequireRole>
            }
          />
          <Route
            path="/empresa"
            element={
              <RequireEmpresa>
                <EmpresaPage />
              </RequireEmpresa>
            }
          />
          <Route path="/acesso-negado" element={<AccessDeniedPage />} />
          <Route
            element={
              <RequireRole
                roles={[
                  ACCESS_PROFILES.ADMIN,
                  ACCESS_PROFILES.COMMERCIAL_OPERATOR,
                ]}
              >
                <RequireEmpresa>
                  <Outlet />
                </RequireEmpresa>
              </RequireRole>
            }
          >
            <Route path="/clientes" element={<ClientesPage />} />
            <Route path="/clientes/novo" element={<ClienteFormPage />} />
            <Route path="/clientes/:id" element={<ClienteFormPage />} />
            {import.meta.env.DEV && (
              <Route
                path="/dev/cliente-select"
                element={<ClienteSelectDevPage />}
              />
            )}
            <Route path="/catalogo" element={<CatalogoPage />} />
            <Route path="/catalogo/novo" element={<ItemCatalogoFormPage />} />
            <Route path="/catalogo/:id" element={<ItemCatalogoFormPage />} />
            <Route path="/catalogo/categorias" element={<CategoriasPage />} />
            <Route path="/vendas" element={<VendasPage />} />
            <Route path="/vendas/nova" element={<VendaFormPage />} />
            <Route path="/vendas/:id" element={<VendaPage />} />
            {import.meta.env.DEV && (
              <Route
                path="/dev/item-select"
                element={<ItemCatalogoSelectDevPage />}
              />
            )}
          </Route>
          <Route
            element={
              <RequireRole
                roles={[
                  ACCESS_PROFILES.ADMIN,
                  ACCESS_PROFILES.FINANCIAL_OPERATOR,
                ]}
              >
                <RequireEmpresa>
                  <Outlet />
                </RequireEmpresa>
              </RequireRole>
            }
          >
            <Route path="/fornecedores" element={<FornecedoresPage />} />
            <Route path="/fornecedores/novo" element={<FornecedorFormPage />} />
            <Route path="/fornecedores/:id" element={<FornecedorFormPage />} />
            {import.meta.env.DEV && (
              <Route
                path="/dev/fornecedor-select"
                element={<FornecedorSelectDevPage />}
              />
            )}
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </Suspense>
  )
}

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <AuthProvider>
          <AuthenticatedRoutes />
        </AuthProvider>
      </BrowserRouter>
    </QueryClientProvider>
  )
}

export default App
