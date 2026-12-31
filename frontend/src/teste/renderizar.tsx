import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router'

import App from '../App'
import type { Perfil } from '../api'
import { CHAVE_SESSAO } from '../sessao'
import { SessaoProvider } from '../SessaoProvider'

export const TOKEN_TESTE = 'token-de-teste'

/** Abre o app inteiro numa rota, opcionalmente já logado com um perfil. */
export function renderizar(rota: string, perfil?: Perfil) {
  if (perfil) {
    localStorage.setItem(
      CHAVE_SESSAO,
      JSON.stringify({
        token: TOKEN_TESTE,
        perfil,
        email: `${perfil.toLowerCase()}@exemplo.dev`,
        expiraEm: new Date(Date.now() + 60 * 60 * 1000).toISOString(),
      }),
    )
  }
  return render(
    <MemoryRouter initialEntries={[rota]}>
      <SessaoProvider>
        <App />
      </SessaoProvider>
    </MemoryRouter>,
  )
}
