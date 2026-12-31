const dataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

/** A API manda LocalDateTime sem fuso, às vezes com nanossegundos: fica só até os milissegundos. */
export function formatarDataHora(iso: string): string {
  return dataHora.format(new Date(iso.slice(0, 23)))
}

export const nomesPerfil = {
  ORGANIZADOR: 'Organizador',
  BILHETERIA: 'Bilheteria',
} as const
