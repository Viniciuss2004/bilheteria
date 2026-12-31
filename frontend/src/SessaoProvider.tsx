import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'

import { api, quandoSessaoExpirar } from './api'
import { CHAVE_SESSAO, ContextoSessao, lerSessaoSalva, type Sessao } from './sessao'

/**
 * Guarda quem está logado. O token fica no localStorage para sobreviver ao F5.
 * Esconder botões por perfil é só conforto: quem garante a permissão é a API.
 */
export function SessaoProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(lerSessaoSalva)

  const sair = useCallback(() => {
    localStorage.removeItem(CHAVE_SESSAO)
    setSessao(null)
  }, [])

  const entrar = useCallback(async (email: string, senha: string) => {
    const resposta = await api.login(email, senha)
    const nova: Sessao = {
      token: resposta.token,
      perfil: resposta.perfil,
      email: email.trim().toLowerCase(),
      expiraEm: resposta.expiraEm,
    }
    localStorage.setItem(CHAVE_SESSAO, JSON.stringify(nova))
    setSessao(nova)
  }, [])

  // Se a API recusar o token (401), a sessão acaba
  useEffect(() => quandoSessaoExpirar(sair), [sair])

  // E acaba sozinha quando o token vence, mesmo sem nenhuma requisição
  useEffect(() => {
    if (!sessao) return
    const restante = new Date(sessao.expiraEm).getTime() - Date.now()
    const timer = setTimeout(sair, Math.max(restante, 0))
    return () => clearTimeout(timer)
  }, [sessao, sair])

  const valor = useMemo(() => ({ sessao, entrar, sair }), [sessao, entrar, sair])
  return <ContextoSessao value={valor}>{children}</ContextoSessao>
}
