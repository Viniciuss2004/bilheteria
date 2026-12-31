import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router'

import { api, comoErroApi, type ErroApi, type Evento, type Lote, type SituacaoLote } from '../api'
import { Carregando } from '../componentes/Carregando'
import { FormNovoEvento, FormNovoLote } from '../componentes/FormsOrganizador'
import { FormVenda } from '../componentes/FormVenda'
import { MensagemErro } from '../componentes/MensagemErro'
import { formatarDataHora } from '../formatar'
import { useSessao } from '../sessao'

interface EventoComLotes {
  evento: Evento
  lotes: Lote[]
}

const NOMES_SITUACAO: Record<SituacaoLote, string> = {
  A_VENDA: 'À venda',
  ESGOTADO: 'Esgotado',
  ENCERRADO: 'Encerrado',
}

/** Os lotes vêm de outro endpoint: busca os de todos os eventos em paralelo. */
async function buscarEventosComLotes(): Promise<EventoComLotes[]> {
  const eventos = await api.eventos()
  const lotes = await Promise.all(eventos.map((evento) => api.lotes(evento.id)))
  return eventos.map((evento, i) => ({ evento, lotes: lotes[i] }))
}

export default function Eventos() {
  const { sessao } = useSessao()
  const [itens, setItens] = useState<EventoComLotes[] | null>(null)
  const [erro, setErro] = useState<ErroApi | null>(null)

  // Busca de novo depois de vender ou criar algo
  const carregar = useCallback(() => {
    buscarEventosComLotes()
      .then((dados) => {
        setItens(dados)
        setErro(null)
      })
      .catch((e) => setErro(comoErroApi(e)))
  }, [])

  // Primeira busca. "ativo" ignora a resposta se a pessoa já saiu da tela.
  useEffect(() => {
    let ativo = true
    buscarEventosComLotes()
      .then((dados) => ativo && setItens(dados))
      .catch((e) => ativo && setErro(comoErroApi(e)))
    return () => {
      ativo = false
    }
  }, [])

  const organizador = sessao?.perfil === 'ORGANIZADOR'

  return (
    <>
      <section className="titulo-com-acao">
        <h1>Eventos</h1>
        {!sessao && (
          <p className="discreto">
            <Link to="/login">Entre</Link> para vender ingressos.
          </p>
        )}
      </section>

      {organizador && <FormNovoEvento token={sessao.token} aoCriar={carregar} />}
      <MensagemErro erro={erro} />
      {!itens && !erro && <Carregando />}
      {itens?.length === 0 && <p className="cartao">Nenhum evento cadastrado ainda.</p>}

      {itens?.map(({ evento, lotes }) => (
        <article key={evento.id} className="cartao">
          <h2>{evento.nome}</h2>
          <p className="discreto">
            {evento.local} · {formatarDataHora(evento.dataHora)}
          </p>

          {lotes.length === 0 ? (
            <p>Nenhum lote ainda.</p>
          ) : (
            <ul className="lotes">
              {lotes.map((lote) => (
                <LoteItem key={lote.codigo} lote={lote} podeVender={!!sessao} aoVender={carregar} />
              ))}
            </ul>
          )}

          {organizador && <FormNovoLote eventoId={evento.id} token={sessao.token} aoCriar={carregar} />}
        </article>
      ))}
    </>
  )
}

function LoteItem({ lote, podeVender, aoVender }: { lote: Lote; podeVender: boolean; aoVender: () => void }) {
  const [vendendo, setVendendo] = useState(false)

  return (
    <li className="lote">
      <div className="lote-resumo">
        <div>
          <strong>{lote.codigo}</strong>
          <small>Vendas até {formatarDataHora(lote.fimVendas)}</small>
        </div>
        <span className="disponivel">
          {lote.quantidadeDisponivel} de {lote.quantidadeTotal} disponíveis
        </span>
        <span className={`selo selo-${lote.situacao.toLowerCase()}`}>{NOMES_SITUACAO[lote.situacao]}</span>
        {podeVender && lote.situacao === 'A_VENDA' && (
          <button type="button" className="secundario" onClick={() => setVendendo(!vendendo)}>
            {vendendo ? 'Fechar' : 'Vender'}
          </button>
        )}
      </div>
      {vendendo && <FormVenda codigoLote={lote.codigo} aoVender={aoVender} />}
    </li>
  )
}
