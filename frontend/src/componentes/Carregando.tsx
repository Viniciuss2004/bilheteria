import { useEffect, useState } from 'react'

/** O plano gratuito do Render desliga a API parada; a primeira resposta pode levar quase 1 minuto. */
export function Carregando() {
  const [demorando, setDemorando] = useState(false)

  useEffect(() => {
    const timer = setTimeout(() => setDemorando(true), 3000)
    return () => clearTimeout(timer)
  }, [])

  return (
    <p className="carregando" role="status">
      Carregando...
      {demorando && <span> A API gratuita pode levar até 1 minuto para acordar.</span>}
    </p>
  )
}
