import { useState } from 'react'
import { Navigate } from 'react-router'

import { comoErroApi, type ErroApi } from '../api'
import { MensagemErro } from '../componentes/MensagemErro'
import { useSessao } from '../sessao'

// Usuários criados pela migração db/demo. Os dados são fictícios.
const SENHA_DEMO = 'Demo@1234'
const USUARIOS_DEMO = [
  { perfil: 'Organizador', email: 'organizador@exemplo.dev', pode: 'cria eventos e lotes, vende e importa CSV' },
  { perfil: 'Bilheteria', email: 'bilheteria@exemplo.dev', pode: 'só vende ingressos' },
]

export default function Login() {
  const { sessao, entrar } = useSessao()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState<ErroApi | null>(null)
  const [enviando, setEnviando] = useState(false)

  // Logou (agora ou antes): volta para os eventos
  if (sessao) return <Navigate to="/" replace />

  async function enviar(evento: { preventDefault: () => void }) {
    evento.preventDefault()
    setErro(null)
    setEnviando(true)
    try {
      await entrar(email, senha)
    } catch (e) {
      setErro(comoErroApi(e))
      setEnviando(false)
    }
  }

  function usarDemo(emailDemo: string) {
    setEmail(emailDemo)
    setSenha(SENHA_DEMO)
    setErro(null)
  }

  return (
    <section className="cartao estreito">
      <h1>Entrar</h1>
      <form onSubmit={enviar} className="formulario">
        <label>
          E-mail
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="username" required />
        </label>
        <label>
          Senha
          <input
            type="password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        <MensagemErro erro={erro} />
        <button type="submit" disabled={enviando}>
          {enviando ? 'Entrando...' : 'Entrar'}
        </button>
      </form>

      <div className="demo">
        <h2>Usuários de demonstração</h2>
        <p>
          Senha dos dois: <code>{SENHA_DEMO}</code>
        </p>
        <ul>
          {USUARIOS_DEMO.map((usuario) => (
            <li key={usuario.email}>
              <div>
                <strong>{usuario.perfil}</strong>: <code>{usuario.email}</code>
                <small>{usuario.pode}</small>
              </div>
              <button type="button" className="secundario" onClick={() => usarDemo(usuario.email)}>
                Usar {usuario.perfil.toLowerCase()}
              </button>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}
