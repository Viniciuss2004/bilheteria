import { createContext, useContext } from 'react'

import type { Perfil } from './api'

export interface Sessao {
  token: string
  perfil: Perfil
  email: string
  expiraEm: string
}

export interface ValorSessao {
  sessao: Sessao | null
  entrar: (email: string, senha: string) => Promise<void>
  sair: () => void
}

export const CHAVE_SESSAO = 'bilheteria.sessao'

export const ContextoSessao = createContext<ValorSessao | null>(null)

/** Lê a sessão guardada no navegador e descarta a que já venceu. */
export function lerSessaoSalva(): Sessao | null {
  try {
    const salva = JSON.parse(localStorage.getItem(CHAVE_SESSAO) ?? 'null') as Sessao | null
    if (salva && new Date(salva.expiraEm) > new Date()) return salva
  } catch {
    // valor corrompido: trata como sem sessão
  }
  localStorage.removeItem(CHAVE_SESSAO)
  return null
}

export function useSessao(): ValorSessao {
  const valor = useContext(ContextoSessao)
  if (!valor) throw new Error('useSessao precisa estar dentro do SessaoProvider')
  return valor
}
