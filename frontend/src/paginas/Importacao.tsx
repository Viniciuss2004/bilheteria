import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'

import { api, comoErroApi, type ErroApi, type Importacao as DadosImportacao, type StatusImportacao } from '../api'
import { MensagemErro } from '../componentes/MensagemErro'
import { formatarDataHora } from '../formatar'
import { useSessao } from '../sessao'

/** De quanto em quanto tempo consulta o status enquanto a fila processa. */
export const INTERVALO_CONSULTA_MS = 2000

const NOMES_STATUS: Record<StatusImportacao, string> = {
  PENDENTE: 'Na fila',
  PROCESSANDO: 'Processando',
  CONCLUIDA: 'Concluída',
  FALHOU: 'Falhou',
}

/** Na fila por 15 consultas (30 s): provavelmente a mensagem se perdeu e vale reprocessar. */
export const CONSULTAS_ATE_PRESA = 15

const terminou = (status: StatusImportacao) => status === 'CONCLUIDA' || status === 'FALHOU'

export default function Importacao() {
  const { sessao } = useSessao()

  if (!sessao) {
    return (
      <section className="cartao">
        <h1>Importação de vendas</h1>
        <p>
          <Link to="/login">Entre como organizador</Link> para importar um CSV.
        </p>
      </section>
    )
  }
  if (sessao.perfil !== 'ORGANIZADOR') {
    return (
      <section className="cartao">
        <h1>Importação de vendas</h1>
        <p>Só o perfil organizador pode importar. A API responde 403 para os outros perfis.</p>
      </section>
    )
  }
  return <TelaImportacao token={sessao.token} />
}

function TelaImportacao({ token }: { token: string }) {
  // O id fica na URL (?id=3): o F5 continua acompanhando a mesma importação
  const [parametros, setParametros] = useSearchParams()
  const id = Number(parametros.get('id')) || null

  const [importacao, setImportacao] = useState<DadosImportacao | null>(null)
  const [arquivo, setArquivo] = useState<File | null>(null)
  const [erro, setErro] = useState<ErroApi | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [consultasNaFila, setConsultasNaFila] = useState(0)

  // Abriu a tela com um id que ainda não carregou: busca uma vez
  useEffect(() => {
    if (!id || importacao?.id === id) return
    let ativo = true
    api
      .importacao(id, token)
      .then((dados) => ativo && setImportacao(dados))
      .catch((e) => ativo && setErro(comoErroApi(e)))
    return () => {
      ativo = false
    }
  }, [id, importacao?.id, token])

  // Enquanto não terminar, consulta de novo 2 s depois da última resposta.
  // setTimeout encadeado em vez de setInterval: nunca há duas consultas ao mesmo tempo.
  useEffect(() => {
    if (!importacao || terminou(importacao.status)) return
    const timer = setTimeout(() => {
      api
        .importacao(importacao.id, token)
        .then((dados) => {
          setConsultasNaFila((n) => (dados.status === 'PENDENTE' ? n + 1 : 0))
          setImportacao(dados)
        })
        .catch((e) => setErro(comoErroApi(e)))
    }, INTERVALO_CONSULTA_MS)
    return () => clearTimeout(timer)
  }, [importacao, token])

  async function enviar(evento: { preventDefault: () => void }) {
    evento.preventDefault()
    if (!arquivo) return
    setErro(null)
    setEnviando(true)
    try {
      const criada = await api.enviarCsv(arquivo, token)
      setImportacao(criada)
      setParametros({ id: String(criada.id) })
    } catch (e) {
      setErro(comoErroApi(e))
    } finally {
      setEnviando(false)
    }
  }

  async function reprocessar() {
    if (!importacao) return
    setErro(null)
    try {
      setConsultasNaFila(0)
      setImportacao(await api.reprocessar(importacao.id, token))
    } catch (e) {
      setErro(comoErroApi(e))
    }
  }

  return (
    <>
      <section className="cartao">
        <h1>Importação de vendas</h1>
        <p>
          Envie um CSV separado por <code>;</code> com o cabeçalho <code>lote;nome;email</code>, até 1 MB. Cada linha
          vende um ingresso; as linhas com erro aparecem na tabela.{' '}
          <a href="/exemplo-importacao.csv" download>
            Baixar exemplo
          </a>
        </p>
        <form onSubmit={enviar} className="formulario linha">
          <input
            type="file"
            accept=".csv,text/csv"
            aria-label="Arquivo CSV"
            onChange={(e) => setArquivo(e.target.files?.[0] ?? null)}
          />
          <button type="submit" disabled={!arquivo || enviando}>
            {enviando ? 'Enviando...' : 'Enviar'}
          </button>
        </form>
        <MensagemErro erro={erro} />
      </section>

      {importacao && (
        <section className="cartao">
          <div className="titulo-com-acao">
            <h2>
              Importação nº {importacao.id} · {importacao.nomeArquivo}
            </h2>
            <span className={`selo selo-${importacao.status.toLowerCase()}`}>{NOMES_STATUS[importacao.status]}</span>
          </div>
          <p className="discreto">Enviada em {formatarDataHora(importacao.criadoEm)}</p>

          {!terminou(importacao.status) && (
            <p role="status">A fila está processando. Esta tela atualiza sozinha a cada 2 segundos.</p>
          )}

          <dl className="totais">
            <div>
              <dt>Vendidos</dt>
              <dd>{importacao.sucessos}</dd>
            </div>
            <div>
              <dt>Com erro</dt>
              <dd>{importacao.falhas}</dd>
            </div>
          </dl>

          {(importacao.status === 'FALHOU' ||
            (importacao.status === 'PENDENTE' && consultasNaFila >= CONSULTAS_ATE_PRESA)) && (
            <div className="alerta alerta-aviso">
              <p>
                {importacao.status === 'FALHOU'
                  ? 'A importação falhou depois de todas as tentativas.'
                  : 'A importação está parada na fila há um tempo.'}{' '}
                As linhas já registradas não são vendidas de novo.
              </p>
              <button type="button" className="secundario" onClick={reprocessar}>
                Reprocessar
              </button>
            </div>
          )}

          {importacao.erros.length > 0 && (
            <div className="rolagem">
              <table>
                <thead>
                  <tr>
                    <th>Linha</th>
                    <th>Erro</th>
                  </tr>
                </thead>
                <tbody>
                  {importacao.erros.map((erroLinha) => (
                    <tr key={erroLinha.linha}>
                      <td>{erroLinha.linha}</td>
                      <td>{erroLinha.mensagem}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </>
  )
}
