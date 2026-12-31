import { useState } from 'react'

import { api, comoErroApi, type ErroApi } from '../api'
import { MensagemErro } from './MensagemErro'

interface PropsForm {
  token: string
  aoCriar: () => void
}

/** Cria um evento. Fica fechado num <details> para não tomar a tela. */
export function FormNovoEvento({ token, aoCriar }: PropsForm) {
  const [nome, setNome] = useState('')
  const [local, setLocal] = useState('')
  const [dataHora, setDataHora] = useState('')
  const [erro, setErro] = useState<ErroApi | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function enviar(evento: { preventDefault: () => void }) {
    evento.preventDefault()
    setErro(null)
    setEnviando(true)
    try {
      await api.criarEvento({ nome, local, dataHora }, token)
      setNome('')
      setLocal('')
      setDataHora('')
      aoCriar()
    } catch (e) {
      setErro(comoErroApi(e))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <details className="cartao">
      <summary>Novo evento</summary>
      <form onSubmit={enviar} className="formulario grade">
        <label>
          Nome
          <input value={nome} onChange={(e) => setNome(e.target.value)} maxLength={150} required />
        </label>
        <label>
          Local
          <input value={local} onChange={(e) => setLocal(e.target.value)} maxLength={150} required />
        </label>
        <label>
          Data e hora
          <input type="datetime-local" value={dataHora} onChange={(e) => setDataHora(e.target.value)} required />
        </label>
        <button type="submit" disabled={enviando}>
          {enviando ? 'Criando...' : 'Criar evento'}
        </button>
        <MensagemErro erro={erro} />
      </form>
    </details>
  )
}

export function FormNovoLote({ eventoId, token, aoCriar }: PropsForm & { eventoId: number }) {
  const [codigo, setCodigo] = useState('')
  const [fimVendas, setFimVendas] = useState('')
  const [quantidade, setQuantidade] = useState('')
  const [erro, setErro] = useState<ErroApi | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function enviar(evento: { preventDefault: () => void }) {
    evento.preventDefault()
    setErro(null)
    setEnviando(true)
    try {
      await api.criarLote(eventoId, { codigo, fimVendas, quantidade: Number(quantidade) }, token)
      setCodigo('')
      setFimVendas('')
      setQuantidade('')
      aoCriar()
    } catch (e) {
      setErro(comoErroApi(e))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <details className="novo-lote">
      <summary>Novo lote</summary>
      <form onSubmit={enviar} className="formulario grade">
        <label>
          Código
          <input
            value={codigo}
            onChange={(e) => setCodigo(e.target.value.toUpperCase())}
            maxLength={40}
            pattern="[A-Za-z0-9\-]+"
            title="Letras, números e hífen"
            placeholder="PISTA-1"
            required
          />
        </label>
        <label>
          Fim das vendas
          <input type="datetime-local" value={fimVendas} onChange={(e) => setFimVendas(e.target.value)} required />
        </label>
        <label>
          Quantidade
          <input
            type="number"
            min={1}
            value={quantidade}
            onChange={(e) => setQuantidade(e.target.value)}
            required
          />
        </label>
        <button type="submit" disabled={enviando}>
          {enviando ? 'Criando...' : 'Criar lote'}
        </button>
        <MensagemErro erro={erro} />
      </form>
    </details>
  )
}
