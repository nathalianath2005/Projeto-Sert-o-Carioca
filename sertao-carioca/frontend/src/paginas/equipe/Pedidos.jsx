import { useCallback, useEffect, useState } from 'react';
import { api } from '../../lib/api.js';
import { STATUS_NOME, fmtData, reais } from '../../lib/formato.js';
import { useIntervalo, useTitulo } from '../../lib/roteador.jsx';
import { useToast } from '../../lib/contexto.jsx';
import { Carregando } from '../../componentes/comuns.jsx';
import { Painel } from './Painel.jsx';

const BOTOES = {
  recebido: [['em_preparo', 'Iniciar preparo', ''], ['cancelado', 'Cancelar', 'perigo']],
  em_preparo: [['pronto', 'Marcar como pronto', ''], ['cancelado', 'Cancelar', 'perigo']],
  pronto: [['entregue', 'Marcar como retirado', ''], ['cancelado', 'Cancelar', 'perigo']],
  entregue: [],
  cancelado: [['recebido', 'Reabrir', 'contorno']],
};
const FILTROS = [['ativos', 'Em andamento'], ['todos', 'Todos'], ...Object.entries(STATUS_NOME)];

let filtroSalvo = 'ativos';

function CartaoPedido({ p, mudarStatus }) {
  return (
    <article className={`cartao-equipe ${p.status === 'recebido' ? 'novo' : ''}`}>
      <div className="sec-linha" style={{ alignItems: 'center' }}><b style={{ fontSize: 18 }}>{p.codigo}</b><span className={`pill ${p.status}`}>{STATUS_NOME[p.status]}</span></div>
      <div className="pequeno muted">{fmtData(p.criado_em)} · {p.nome_cliente}{p.telefone ? ' · ' + p.telefone : ''}</div>
      <ul>{p.itens.map((i, n) => <li key={n}><b>{i.quantidade}×</b> {i.nome_prato}{i.observacao && <span className="muted"> ({i.observacao})</span>}</li>)}</ul>
      {p.observacao && <div className="pequeno"><b>Obs.:</b> {p.observacao}</div>}
      <div className="sec-linha"><span className="pequeno muted">{p.forma_pagamento} na retirada</span><b>{reais(p.total_centavos)}</b></div>
      <div className="acoes-linha">
        {BOTOES[p.status].map(([s, t, c]) => (
          <button key={s} type="button" className={`btn pequeno ${c}`} onClick={() => mudarStatus(p, s)}>{t}</button>
        ))}
      </div>
    </article>
  );
}

export default function PedidosEquipe() {
  useTitulo('Pedidos · Equipe');
  const toast = useToast();
  const [filtro, setFiltro] = useState(filtroSalvo);
  const [lista, setLista] = useState(null);

  const carregar = useCallback(async (silencioso = false) => {
    try { setLista(await api('/api/admin/pedidos?filtro=' + filtro)); }
    catch (e) { if (!silencioso) toast(e.message); }
  }, [filtro, toast]);

  useEffect(() => { filtroSalvo = filtro; carregar(); }, [filtro, carregar]);
  const recarregarSilencioso = useCallback(() => carregar(true), [carregar]);
  useIntervalo(recarregarSilencioso, 8000);

  const mudarStatus = async (p, status) => {
    if (status === 'cancelado' && !window.confirm('Cancelar este pedido?')) return;
    try {
      await api('/api/admin/pedidos/' + p.id, { method: 'PATCH', body: { status } });
      toast('Status atualizado');
      await carregar();
    } catch (e) { toast(e.message); }
  };

  return (
    <Painel ativo="pedidos">
      <div className="sec-linha" style={{ alignItems: 'center', flexWrap: 'wrap' }}>
        <h1 className="titulo-pagina" style={{ fontSize: 26 }}>Pedidos</h1>
        <div className="filtros">
          <label className="sr" htmlFor="fp">Filtrar</label>
          <select id="fp" value={filtro} onChange={(e) => setFiltro(e.target.value)}>
            {FILTROS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
          </select>
          {lista && <span className="pequeno muted">{lista.length} {lista.length === 1 ? 'pedido' : 'pedidos'}</span>}
        </div>
      </div>
      <p className="pequeno muted" style={{ margin: 0 }}>A lista se atualiza sozinha a cada 8 segundos.</p>
      {!lista ? <Carregando /> : (
        <div className="quadro">
          {lista.length
            ? lista.map((p) => <CartaoPedido key={p.id} p={p} mudarStatus={mudarStatus} />)
            : <div className="vazio" style={{ gridColumn: '1/-1' }}>Nenhum pedido nesta lista.</div>}
        </div>
      )}
    </Painel>
  );
}
