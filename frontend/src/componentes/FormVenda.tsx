import { useState } from 'react'

import { api, comoErroApi, type ErroApi, type Ingresso } from '../api'
import { useSessao } from '../sessao'
import { MensagemErro } from './MensagemErro'

export function FormVenda({ codigoLote, aoVender }: { codigoLote: string; aoVender: () => void }) {
  const { sessao } = useSessao()
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [erro, setErro] = useState<ErroApi | null>(null)
  const [vendido, setVendido] = useState<Ingresso | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function enviar(evento: { preventDefault: () => void }) {
    evento.preventDefault()
    if (!sessao) return
    setErro(null)
    setVendido(null)
    setEnviando(true)
    try {
      const ingresso = await api.vender({ codigoLote, nome, email }, sessao.token)
      setVendido(ingresso)
      setNome('')
      setEmail('')
      aoVender() // recarrega a lista para mostrar a nova quantidade disponível
    } catch (e) {
      setErro(comoErroApi(e))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form onSubmit={enviar} className="formulario venda">
      <label>
        Nome do participante
        <input value={nome} onChange={(e) => setNome(e.target.value)} maxLength={150} required />
      </label>
      <label>
        E-mail do participante
        <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} maxLength={150} required />
      </label>
      <button type="submit" disabled={enviando}>
        {enviando ? 'Vendendo...' : 'Confirmar venda'}
      </button>
      <MensagemErro erro={erro} />
      {vendido && (
        <p className="alerta alerta-sucesso" role="status">
          Ingresso vendido para {vendido.nome}. Código: <code>{vendido.codigo}</code>
        </p>
      )}
    </form>
  )
}
