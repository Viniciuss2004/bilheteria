import type { ErroApi } from '../api'

/** Mostra a mensagem que veio da API e, no 400, cada campo inválido. */
export function MensagemErro({ erro }: { erro: ErroApi | null }) {
  if (!erro) return null
  const campos = Object.entries(erro.campos)

  return (
    <div className="alerta alerta-erro" role="alert">
      <p>{erro.message}</p>
      {campos.length > 0 && (
        <ul>
          {campos.map(([campo, mensagem]) => (
            <li key={campo}>
              <strong>{campo}</strong>: {mensagem}
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
