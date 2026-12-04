import { useState } from 'react';
import { api } from '../../lib/api.js';
import { useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { Aviso, Carregando } from '../../componentes/comuns.jsx';
import { Painel } from './Painel.jsx';

const GRUPOS = [
  [null, [['nome', 'Nome do restaurante'], ['slogan', 'Frase de destaque (tela inicial)']]],
  ['História', [
    ['historia_titulo1', 'Título da seção 1'], ['historia_texto1', 'Texto da seção 1', 'area'],
    ['historia_titulo2', 'Título da seção 2'], ['historia_texto2', 'Texto da seção 2', 'area'],
    ['historia_titulo3', 'Título da seção 3'], ['historia_texto3', 'Texto da seção 3', 'area'],
  ]],
  ['Localização e contato', [
    ['endereco_nome', 'Nome do local'], ['endereco_linha', 'Endereço'], ['referencia', 'Como chegar / ponto de referência'],
    ['horario', 'Horário de funcionamento'], ['telefone', 'Telefone'], ['mapa_busca', 'Busca usada no mapa'],
  ]],
];

function Form({ inicial }) {
  const [f, setF] = useState(inicial);
  const [aviso, setAviso] = useState({ msg: '', tipo: 'erro' });
  const [salvando, setSalvando] = useState(false);

  const salvar = async (e) => {
    e.preventDefault();
    setAviso({ msg: '' }); setSalvando(true);
    try {
      setF(await api('/api/admin/restaurante', { method: 'PUT', body: f }));
      setAviso({ msg: 'Informações salvas! Já aparecem no sistema.', tipo: 'ok' });
    } catch (err) { setAviso({ msg: err.message, tipo: 'erro' }); }
    setSalvando(false);
  };

  return (
    <form onSubmit={salvar} style={{ display: 'flex', flexDirection: 'column', gap: 16, maxWidth: 680 }} noValidate>
      {GRUPOS.map(([titulo, campos]) => (
        <div key={titulo || 'g'} style={{ display: 'contents' }}>
          {titulo && <h2 className="sec">{titulo}</h2>}
          {campos.map(([k, rot, tipo]) => (
            <div key={k} className="campo">
              <label htmlFor={k}>{rot}</label>
              {tipo === 'area'
                ? <textarea id={k} rows={4} maxLength={2000} value={f[k] || ''} onChange={(e) => setF({ ...f, [k]: e.target.value })} />
                : <input id={k} type="text" maxLength={2000} value={f[k] || ''} onChange={(e) => setF({ ...f, [k]: e.target.value })} />}
            </div>
          ))}
        </div>
      ))}
      <Aviso msg={aviso.msg} tipo={aviso.tipo} />
      <button className="btn" type="submit" style={{ alignSelf: 'flex-start' }} disabled={salvando}>{salvando ? 'Salvando…' : 'Salvar informações'}</button>
    </form>
  );
}

export default function Restaurante() {
  useTitulo('Restaurante · Equipe');
  const { dados, erro, carregando } = useCarregar(() => api('/api/restaurante'));
  return (
    <Painel ativo="restaurante">
      <h1 className="titulo-pagina" style={{ fontSize: 26 }}>Informações do restaurante</h1>
      {carregando ? <Carregando /> : erro ? <Aviso msg={erro.message} /> : <Form inicial={dados} />}
    </Painel>
  );
}
