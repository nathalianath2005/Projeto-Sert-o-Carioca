import { useEffect, useState } from 'react';
import { api, sessaoEquipe } from '../../lib/api.js';
import { navegar, useTitulo } from '../../lib/roteador.jsx';
import { Aviso } from '../../componentes/comuns.jsx';

const ABAS = [['pedidos', 'Pedidos'], ['cardapio', 'Cardápio'], ['restaurante', 'Restaurante'], ['banco', 'Banco de dados'], ['conta', 'Minha conta']];

export const logado = () => !!sessaoEquipe.token();

const TopoEquipe = () => (
  <header className="topo-marca">
    <div><div className="nome">Painel da equipe</div><div className="sub">Sertão Carioca</div></div>
    <a className="btn branco-contorno pequeno" href="#/">Ver o sistema</a>
  </header>
);

// Moldura das telas da equipe. Sem login, manda para a tela de entrar.
export function Painel({ ativo, children }) {
  const ok = logado();
  useEffect(() => { if (!ok) navegar('#/equipe'); }, [ok]);
  if (!ok) return null;

  const sair = async (e) => {
    e.preventDefault();
    try { await api('/api/logout', { method: 'POST', body: {} }); } catch { /* ignora */ }
    sessaoEquipe.definir('');
    navegar('#/equipe');
  };

  return (
    <div className="tela larga">
      <TopoEquipe />
      <nav className="abas" aria-label="Seções do painel">
        {ABAS.map(([id, t]) => (
          <a key={id} href={`#/equipe/${id}`} className={ativo === id ? 'ativo' : ''} aria-current={ativo === id ? 'page' : undefined}>{t}</a>
        ))}
        <a href="#/equipe" className="sair" onClick={sair}>Sair</a>
      </nav>
      <main className="conteudo">{children}</main>
    </div>
  );
}

export function Login() {
  useTitulo('Painel da equipe');
  const [usuario, setUsuario] = useState('');
  const [senha, setSenha] = useState('');
  const [aviso, setAviso] = useState('');
  const [enviando, setEnviando] = useState(false);
  const jaLogado = logado();
  useEffect(() => { if (jaLogado) navegar('#/equipe/pedidos'); }, [jaLogado]);
  if (jaLogado) return null;

  const entrar = async (e) => {
    e.preventDefault();
    setAviso(''); setEnviando(true);
    try {
      const r = await api('/api/login', { method: 'POST', body: { usuario, senha } });
      sessaoEquipe.definir(r.token);
      navegar('#/equipe/pedidos');
    } catch (err) { setAviso(err.message); setEnviando(false); }
  };

  return (
    <div className="tela">
      <TopoEquipe />
      <main className="conteudo">
        <form className="login-caixa" onSubmit={entrar} noValidate>
          <h1 className="titulo-pagina" style={{ fontSize: 26 }}>Entrar</h1>
          <p className="muted" style={{ margin: 0 }}>Acesso exclusivo da equipe do restaurante.</p>
          <div className="campo"><label htmlFor="u">Usuário</label><input id="u" type="text" autoComplete="username" required value={usuario} onChange={(e) => setUsuario(e.target.value)} /></div>
          <div className="campo"><label htmlFor="s">Senha</label><input id="s" type="password" autoComplete="current-password" required value={senha} onChange={(e) => setSenha(e.target.value)} /></div>
          <Aviso msg={aviso} />
          <button className="btn bloco" type="submit" disabled={enviando}>{enviando ? 'Entrando…' : 'Entrar'}</button>
        </form>
      </main>
    </div>
  );
}
