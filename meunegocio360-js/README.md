# MeuNegocio360 — frontend

Frontend do MeuNegocio360 em React 19, Vite e Bootstrap 5.

As funcionalidades de login, empresa, clientes e navegação estão especificadas em [RF-FE-001](../docs/requisitos/frontend/RF-FE-001.md), [RF-FE-002](../docs/requisitos/frontend/RF-FE-002.md), [RF-FE-003](../docs/requisitos/frontend/RF-FE-003.md) e [RF-FE-006](../docs/requisitos/frontend/RF-FE-006.md). Os padrões visuais e técnicos estão em [RNF-FE.md](../docs/requisitos/frontend/RNF-FE.md).

## Desenvolvimento local

Na raiz do repositório, configure as variáveis conforme `.env.example` e inicie o backend Núcleo. Em seguida:

```powershell
cd meunegocio360-js
npm install
npm run dev
```

O Vite encaminha `/api` para `http://localhost:8080`; o frontend usa a URL relativa `/api/v1` para manter as chamadas na mesma origem. Variáveis `VITE_*` são públicas e não podem conter segredos.

O módulo de clientes está disponível em `/clientes` para os perfis `ADMIN` e `OPERADOR_COMERCIAL`. A rota de apoio do seletor `/dev/cliente-select` é registrada somente no modo de desenvolvimento.

A navegação por perfil, o foco entre rotas, o skip link e o rodapé compartilhado seguem o RF-FE-006. O módulo de vendas está disponível em `/vendas`, `/vendas/nova` e `/vendas/:id` para os perfis `ADMIN` e `OPERADOR_COMERCIAL`; o `OPERADOR_FINANCEIRO` recebe acesso negado.

## Comandos

```powershell
npm run lint
npm run format
npm run build
```

Os requisitos gerais do projeto estão em [GERAIS.md](../docs/requisitos/GERAIS.md).
