import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { api, type Lote } from '../api'
import { renderizar, TOKEN_TESTE } from '../teste/renderizar'

const lote = (codigo: string, situacao: Lote['situacao'], disponivel: number): Lote => ({
  codigo,
  eventoId: 1,
  fimVendas: '2030-01-10T23:59:00',
  quantidadeTotal: 100,
  quantidadeDisponivel: disponivel,
  situacao,
})

describe('Eventos', () => {
  beforeEach(() => {
    vi.spyOn(api, 'eventos').mockResolvedValue([
      { id: 1, nome: 'Festival de Verão', local: 'Arena Central', dataHora: '2030-01-15T20:00:00' },
    ])
    vi.spyOn(api, 'lotes').mockResolvedValue([lote('PISTA-1', 'A_VENDA', 40), lote('VIP-1', 'ESGOTADO', 0)])
  })

  it('visitante vê os lotes, mas não vê botão de vender nem de criar', async () => {
    renderizar('/')

    expect(await screen.findByText('Festival de Verão')).toBeInTheDocument()
    expect(screen.getByText('40 de 100 disponíveis')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Vender' })).not.toBeInTheDocument()
    expect(screen.queryByText('Novo evento')).not.toBeInTheDocument()
  })

  it('bilheteria vende só no lote à venda e não cria eventos', async () => {
    renderizar('/', 'BILHETERIA')

    await screen.findByText('Festival de Verão')
    expect(screen.getAllByRole('button', { name: 'Vender' })).toHaveLength(1)
    expect(screen.queryByText('Novo evento')).not.toBeInTheDocument()
  })

  it('organizador vê os formulários de evento e de lote', async () => {
    renderizar('/', 'ORGANIZADOR')

    await screen.findByText('Festival de Verão')
    expect(screen.getByText('Novo evento')).toBeInTheDocument()
    expect(screen.getByText('Novo lote')).toBeInTheDocument()
  })

  it('vende com o token da sessão e recarrega a quantidade disponível', async () => {
    const vender = vi.spyOn(api, 'vender').mockResolvedValue({
      codigo: '0b8f3c1e-0000-4000-8000-000000000001',
      codigoLote: 'PISTA-1',
      nome: 'Ana Exemplo',
      email: 'ana@exemplo.dev',
      compradoEm: '2030-01-01T10:00:00',
    })
    renderizar('/', 'BILHETERIA')

    await userEvent.click(await screen.findByRole('button', { name: 'Vender' }))
    await userEvent.type(screen.getByLabelText('Nome do participante'), 'Ana Exemplo')
    await userEvent.type(screen.getByLabelText('E-mail do participante'), 'ana@exemplo.dev')
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar venda' }))

    const aviso = await screen.findByText(/Ingresso vendido para Ana Exemplo/)
    expect(within(aviso).getByText('0b8f3c1e-0000-4000-8000-000000000001')).toBeInTheDocument()
    expect(vender).toHaveBeenCalledWith(
      { codigoLote: 'PISTA-1', nome: 'Ana Exemplo', email: 'ana@exemplo.dev' },
      TOKEN_TESTE,
    )
    expect(api.eventos).toHaveBeenCalledTimes(2)
  })
})
