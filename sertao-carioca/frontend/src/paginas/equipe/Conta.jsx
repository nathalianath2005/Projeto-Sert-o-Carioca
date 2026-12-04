import { useState } from 'react';
import { api } from '../../lib/api.js';
import { useTitulo } from '../../lib/roteador.jsx';
import { Aviso } from '../../componentes/comuns.jsx';
import { Painel } from './Painel.jsx';

const VAZIO = { atual: '', nova: '', confirmar: '' };

export default function Conta() {
  useTitulo('Minha conta · Equipe');
  const [f, setF] = useState(VAZIO);
  const [aviso, setAviso] = useState({ msg: '', tipo: 'erro' });
  const campo = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const salvar = async (e) => {
    e.preventDefault();
    if (f.nova !== f.confirmar) { setAviso({ msg: 'A confirmação não é igual à nova senha.', tipo: 'erro' }); return; }
    try {
      await api('/api/admin/senha', { method: 'POST', body: { atual: f.atual, nova: f.nova } });
      setF(VAZIO);
      setAviso({ msg: 'Senha alterada com sucesso!', tipo: 'ok' });
    } catch (err) { setAviso({ msg: err.message, tipo: 'erro' }); }
  };

  return (
    <Painel ativo="conta">
      <h1 className="titulo-pagina" style={{ fontSize: 26 }}>Minha conta</h1>
      <form onSubmit={salvar} style={{ display: 'flex', flexDirection: 'column', gap: 16, maxWidth: 380 }} noValidate>
        <h2 className="sec">Trocar senha</h2>
        <div className="campo"><label htmlFor="a">Senha atual</label><input id="a" type="password" autoComplete="current-password" required value={f.atual} onChange={campo('atual')} /></div>
        <div className="campo"><label htmlFor="n">Nova senha (mínimo 6 caracteres)</label><input id="n" type="password" autoComplete="new-password" required value={f.nova} onChange={campo('nova')} /></div>
        <div className="campo"><label htmlFor="c">Repita a nova senha</label><input id="c" type="password" autoComplete="new-password" required value={f.confirmar} onChange={campo('confirmar')} /></div>
        <Aviso msg={aviso.msg} tipo={aviso.tipo} />
        <button className="btn" type="submit" style={{ alignSelf: 'flex-start' }}>Salvar nova senha</button>
      </form>
    </Painel>
  );
}
