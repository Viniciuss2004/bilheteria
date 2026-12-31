import { Link, Navigate, NavLink, Route, Routes, useNavigate } from 'react-router'

import { nomesPerfil } from './formatar'
import Eventos from './paginas/Eventos'
import Importacao from './paginas/Importacao'
import Login from './paginas/Login'
import { useSessao } from './sessao'

export default function App() {
  return (
    <div className="pagina">
      <Cabecalho />
      <main className="conteudo">
        <Routes>
          <Route path="/" element={<Eventos />} />
          <Route path="/login" element={<Login />} />
          <Route path="/importacao" element={<Importacao />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      <footer className="rodape">
        Projeto de estudo com dados fictícios ·{' '}
        <a href="https://github.com/Viniciuss2004/bilheteria">código no GitHub</a> ·{' '}
        <a href="/swagger-ui.html">documentação da API</a>
      </footer>
    </div>
  )
}

function Cabecalho() {
  const { sessao, sair } = useSessao()
  const navegar = useNavigate()

  function sairDaConta() {
    sair()
    navegar('/')
  }

  return (
    <header className="cabecalho">
      <Link to="/" className="marca">
        <img src="/favicon.svg" alt="" width="24" height="24" />
        Bilheteria
      </Link>
      <nav className="menu">
        <NavLink to="/" end>
          Eventos
        </NavLink>
        {sessao?.perfil === 'ORGANIZADOR' && <NavLink to="/importacao">Importação</NavLink>}
        {sessao ? (
          <>
            <span className="usuario" title={sessao.email}>
              {nomesPerfil[sessao.perfil]}
            </span>
            <button type="button" className="botao-link" onClick={sairDaConta}>
              Sair
            </button>
          </>
        ) : (
          <NavLink to="/login">Entrar</NavLink>
        )}
      </nav>
    </header>
  )
}
