import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { api, ErroApi } from '../api'
import { renderizar } from '../teste/renderizar'

describe('Login', () => {
  it('o botão de demonstração preenche o formulário e o erro da API aparece', async () => {
    const login = vi.spyOn(api, 'login').mockRejectedValue(new ErroApi(401, 'E-mail ou senha inválidos'))
    renderizar('/login')

    await userEvent.click(screen.getByRole('button', { name: 'Usar organizador' }))
    expect(screen.getByLabelText('E-mail')).toHaveValue('organizador@exemplo.dev')

    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha inválidos')
    expect(login).toHaveBeenCalledWith('organizador@exemplo.dev', 'Demo@1234')
  })

  it('depois de entrar como organizador, mostra o perfil e o menu de importação', async () => {
    vi.spyOn(api, 'login').mockResolvedValue({
      token: 'novo-token',
      tipo: 'Bearer',
      expiraEm: new Date(Date.now() + 3_600_000).toISOString(),
      perfil: 'ORGANIZADOR',
    })
    vi.spyOn(api, 'eventos').mockResolvedValue([])
    renderizar('/login')

    await userEvent.type(screen.getByLabelText('E-mail'), 'organizador@exemplo.dev')
    await userEvent.type(screen.getByLabelText('Senha'), 'Demo@1234')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('heading', { name: 'Eventos' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Importação' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sair' })).toBeInTheDocument()
  })
})
