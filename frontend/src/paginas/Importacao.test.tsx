import { screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { api, type Importacao } from '../api'
import { renderizar } from '../teste/renderizar'
import { CONSULTAS_ATE_PRESA, INTERVALO_CONSULTA_MS } from './Importacao'

const importacao = (dados: Partial<Importacao>): Importacao => ({
  id: 7,
  nomeArquivo: 'vendas.csv',
  status: 'PROCESSANDO',
  criadoEm: '2030-01-01T10:00:00.123456789',
  sucessos: 0,
  falhas: 0,
  erros: [],
  ...dados,
})

describe('Importação', () => {
  it('consulta o status a cada 2 segundos e para quando a importação conclui', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const consultar = vi
      .spyOn(api, 'importacao')
      .mockResolvedValueOnce(importacao({ status: 'PROCESSANDO' }))
      .mockResolvedValueOnce(
        importacao({
          status: 'CONCLUIDA',
          sucessos: 2,
          falhas: 1,
          erros: [{ linha: 4, mensagem: 'Lote XX-9 não encontrado' }],
        }),
      )
    renderizar('/importacao?id=7', 'ORGANIZADOR')

    expect(await screen.findByText('Processando')).toBeInTheDocument()

    await vi.advanceTimersByTimeAsync(INTERVALO_CONSULTA_MS)
    expect(await screen.findByText('Concluída')).toBeInTheDocument()
    expect(screen.getByText('Lote XX-9 não encontrado')).toBeInTheDocument()

    // Concluiu: mesmo esperando bem mais, não consulta de novo
    await vi.advanceTimersByTimeAsync(INTERVALO_CONSULTA_MS * 5)
    expect(consultar).toHaveBeenCalledTimes(2)
  })

  it('mostra o botão de reprocessar quando a importação falhou', async () => {
    vi.spyOn(api, 'importacao').mockResolvedValue(importacao({ status: 'FALHOU' }))
    renderizar('/importacao?id=7', 'ORGANIZADOR')

    expect(await screen.findByText('Falhou')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Reprocessar' })).toBeInTheDocument()
  })

  it('na fila, só oferece reprocessar depois de 30 segundos parada', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    // Um objeto novo por resposta, como o JSON da API de verdade
    const consultar = vi
      .spyOn(api, 'importacao')
      .mockImplementation(async () => importacao({ status: 'PENDENTE' }))
    renderizar('/importacao?id=7', 'ORGANIZADOR')

    expect(await screen.findByText('Na fila')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Reprocessar' })).not.toBeInTheDocument()

    // Avança o relógio até a 15ª consulta seguida com a importação na fila (a 1ª é a busca inicial)
    for (let i = 0; i < 50 && consultar.mock.calls.length <= CONSULTAS_ATE_PRESA; i++) {
      await vi.advanceTimersByTimeAsync(INTERVALO_CONSULTA_MS)
    }
    expect(await screen.findByRole('button', { name: 'Reprocessar' })).toBeInTheDocument()
  })

  it('bilheteria não vê o envio de arquivo', () => {
    renderizar('/importacao', 'BILHETERIA')

    expect(screen.getByText(/Só o perfil organizador pode importar/)).toBeInTheDocument()
    expect(screen.queryByLabelText('Arquivo CSV')).not.toBeInTheDocument()
  })
})
