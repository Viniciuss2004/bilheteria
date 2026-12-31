import { describe, expect, it, vi } from 'vitest'

import { api, ErroApi, quandoSessaoExpirar } from './api'

function respostaJson(status: number, corpo: unknown) {
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { 'Content-Type': status >= 400 ? 'application/problem+json' : 'application/json' },
  })
}

describe('api', () => {
  it('envia o token no cabeçalho Authorization', async () => {
    const fetch = vi.spyOn(globalThis, 'fetch').mockResolvedValue(respostaJson(200, { id: 1 }))

    await api.importacao(1, 'abc')

    const cabecalhos = fetch.mock.calls[0][1]?.headers as Record<string, string>
    expect(cabecalhos.Authorization).toBe('Bearer abc')
  })

  it('transforma o ProblemDetail em ErroApi com a mensagem e os campos', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      respostaJson(400, {
        title: 'Dados inválidos',
        detail: 'Um ou mais campos estão inválidos',
        campos: { email: 'deve ser um endereço de e-mail bem formado' },
      }),
    )

    const erro = await api.vender({ codigoLote: 'A', nome: 'Ana', email: 'x' }, 'abc').catch((e: unknown) => e)

    expect(erro).toBeInstanceOf(ErroApi)
    expect(erro).toMatchObject({
      status: 400,
      message: 'Um ou mais campos estão inválidos',
      campos: { email: 'deve ser um endereço de e-mail bem formado' },
    })
  })

  it('falha de rede vira uma mensagem que a pessoa entende', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(api.eventos()).rejects.toMatchObject({ status: 0, message: expect.stringContaining('API') })
  })

  it('401 com token encerra a sessão, mas senha errada no login não', async () => {
    const encerrar = vi.fn()
    quandoSessaoExpirar(encerrar)
    vi.spyOn(globalThis, 'fetch').mockImplementation(async () =>
      respostaJson(401, { title: 'Não autenticado', detail: 'E-mail ou senha inválidos' }),
    )

    await expect(api.login('ana@exemplo.dev', 'errada')).rejects.toBeInstanceOf(ErroApi)
    expect(encerrar).not.toHaveBeenCalled()

    await expect(api.importacao(1, 'token-vencido')).rejects.toBeInstanceOf(ErroApi)
    expect(encerrar).toHaveBeenCalledOnce()
  })
})
