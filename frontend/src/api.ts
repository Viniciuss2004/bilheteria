// Tipos iguais aos records da API. As datas chegam como texto ISO.

export type Perfil = 'ORGANIZADOR' | 'BILHETERIA'
export type SituacaoLote = 'A_VENDA' | 'ESGOTADO' | 'ENCERRADO'
export type StatusImportacao = 'PENDENTE' | 'PROCESSANDO' | 'CONCLUIDA' | 'FALHOU'

export interface Evento {
  id: number
  nome: string
  local: string
  dataHora: string
}

export interface Lote {
  codigo: string
  eventoId: number
  fimVendas: string
  quantidadeTotal: number
  quantidadeDisponivel: number
  situacao: SituacaoLote
}

export interface Ingresso {
  codigo: string
  codigoLote: string
  nome: string
  email: string
  compradoEm: string
}

export interface ErroLinha {
  linha: number
  mensagem: string
}

export interface Importacao {
  id: number
  nomeArquivo: string
  status: StatusImportacao
  criadoEm: string
  sucessos: number
  falhas: number
  erros: ErroLinha[]
}

export interface RespostaLogin {
  token: string
  tipo: string
  expiraEm: string
  perfil: Perfil
}

export interface NovoEvento {
  nome: string
  local: string
  dataHora: string
}

export interface NovoLote {
  codigo: string
  fimVendas: string
  quantidade: number
}

export interface NovaVenda {
  codigoLote: string
  nome: string
  email: string
}

/** Erro da API (ProblemDetail) ou da rede, já com a mensagem pronta para mostrar. */
export class ErroApi extends Error {
  readonly status: number
  /** Campos inválidos do 400: nome do campo e mensagem. */
  readonly campos: Record<string, string>

  constructor(status: number, mensagem: string, campos: Record<string, string> = {}) {
    super(mensagem)
    this.name = 'ErroApi'
    this.status = status
    this.campos = campos
  }
}

export function comoErroApi(erro: unknown): ErroApi {
  return erro instanceof ErroApi ? erro : new ErroApi(0, 'Erro inesperado. Tente de novo.')
}

// Quem cuida da sessão se registra aqui para saber quando o token deixou de valer
let aoSessaoExpirar: () => void = () => {}

export function quandoSessaoExpirar(acao: () => void) {
  aoSessaoExpirar = acao
}

interface Opcoes {
  metodo?: 'GET' | 'POST'
  corpo?: unknown
  token?: string | null
}

interface Problema {
  title?: string
  detail?: string
  campos?: Record<string, string>
}

async function requisicao<T>(caminho: string, { metodo = 'GET', corpo, token }: Opcoes = {}): Promise<T> {
  const cabecalhos: Record<string, string> = { Accept: 'application/json' }
  if (token) cabecalhos.Authorization = `Bearer ${token}`

  let body: BodyInit | undefined
  if (corpo instanceof FormData) {
    // Sem Content-Type: o navegador monta o multipart e coloca o boundary
    body = corpo
  } else if (corpo !== undefined) {
    cabecalhos['Content-Type'] = 'application/json'
    body = JSON.stringify(corpo)
  }

  let resposta: Response
  try {
    resposta = await fetch(caminho, { method: metodo, headers: cabecalhos, body })
  } catch {
    throw new ErroApi(0, 'Não foi possível falar com a API. Confira sua conexão e tente de novo.')
  }

  if (!resposta.ok) {
    // 401 com token enviado: o token venceu ou ficou inválido
    if (resposta.status === 401 && token) aoSessaoExpirar()
    throw await lerErro(resposta)
  }
  return (await resposta.json()) as T
}

/** Os erros da API seguem o ProblemDetail (RFC 9457): a mensagem para a pessoa fica em "detail". */
async function lerErro(resposta: Response): Promise<ErroApi> {
  try {
    const problema = (await resposta.json()) as Problema
    const mensagem = problema.detail ?? problema.title ?? `A API respondeu com erro ${resposta.status}`
    return new ErroApi(resposta.status, mensagem, problema.campos ?? {})
  } catch {
    return new ErroApi(resposta.status, `A API respondeu com erro ${resposta.status}`)
  }
}

export const api = {
  login: (email: string, senha: string) =>
    requisicao<RespostaLogin>('/api/auth/login', { metodo: 'POST', corpo: { email, senha } }),

  eventos: () => requisicao<Evento[]>('/api/eventos'),

  lotes: (eventoId: number) => requisicao<Lote[]>(`/api/eventos/${eventoId}/lotes`),

  criarEvento: (dados: NovoEvento, token: string) =>
    requisicao<Evento>('/api/eventos', { metodo: 'POST', corpo: dados, token }),

  criarLote: (eventoId: number, dados: NovoLote, token: string) =>
    requisicao<Lote>(`/api/eventos/${eventoId}/lotes`, { metodo: 'POST', corpo: dados, token }),

  vender: (dados: NovaVenda, token: string) =>
    requisicao<Ingresso>('/api/ingressos', { metodo: 'POST', corpo: dados, token }),

  enviarCsv: (arquivo: File, token: string) => {
    const formulario = new FormData()
    formulario.append('arquivo', arquivo)
    return requisicao<Importacao>('/api/importacoes', { metodo: 'POST', corpo: formulario, token })
  },

  importacao: (id: number, token: string) => requisicao<Importacao>(`/api/importacoes/${id}`, { token }),

  reprocessar: (id: number, token: string) =>
    requisicao<Importacao>(`/api/importacoes/${id}/reprocessar`, { metodo: 'POST', token }),
}
