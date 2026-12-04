import { useState } from 'react';
import { api, sessaoEquipe } from '../../lib/api.js';
import { useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { useToast } from '../../lib/contexto.jsx';
import { Aviso, Carregando } from '../../componentes/comuns.jsx';
import { Painel } from './Painel.jsx';

const EXEMPLOS = [
  ['Pedidos com itens', `SELECT p.codigo, p.nome_cliente, p.status, i.quantidade, i.nome_prato, p.criado_em\nFROM pedidos p JOIN itens_pedido i ON i.pedido_id = p.id\nORDER BY p.id DESC`],
  ['Pratos mais vendidos', `SELECT i.nome_prato, SUM(i.quantidade) AS vendidos\nFROM itens_pedido i JOIN pedidos p ON p.id = i.pedido_id\nWHERE p.status <> 'cancelado'\nGROUP BY i.nome_prato ORDER BY vendidos DESC`],
  ['Cardápio com categoria', `SELECT c.nome AS categoria, p.nome, p.preco_centavos, p.ativo\nFROM pratos p JOIN categorias c ON c.id = p.categoria_id\nORDER BY c.ordem, p.nome`],
  ['Ingredientes por prato', `SELECT p.nome AS prato, GROUP_CONCAT(i.nome ORDER BY i.id SEPARATOR ', ') AS ingredientes\nFROM pratos p JOIN prato_ingredientes pi ON pi.prato_id = p.id JOIN ingredientes i ON i.id = pi.ingrediente_id\nGROUP BY p.id, p.nome`],
  ['Faturamento', `SELECT COUNT(*) AS pedidos, SUM(total_centavos) / 100.0 AS total_em_reais\nFROM pedidos WHERE status <> 'cancelado'`],
];

const celula = (v) => (v === null || v === undefined ? <span className="muted">—</span> : String(v));

function Tabela({ colunas, linhas }) {
  if (!linhas.length) return <div className="vazio">Nenhum registro.</div>;
  return (
    <div className="tabela-wrap">
      <table className="dados">
        <thead><tr>{colunas.map((c) => <th key={c}>{c}</th>)}</tr></thead>
        <tbody>
          {linhas.map((l, n) => (
            <tr key={n}>{colunas.map((c) => <td key={c} title={l[c] == null ? '' : String(l[c])}>{celula(l[c])}</td>)}</tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default function Banco() {
  useTitulo('Banco de dados · Equipe');
  const toast = useToast();
  const { dados: info, erro, carregando } = useCarregar(() => api('/api/admin/banco'));
  const [aberta, setAberta] = useState('');
  const [sql, setSql] = useState('');
  const [resultado, setResultado] = useState(null); // { tipo, ... }

  const abrirTabela = async (t) => {
    setAberta(t.nome);
    try { setResultado({ tipo: 'tabela', info: t, ...(await api('/api/admin/banco/tabela/' + encodeURIComponent(t.nome))) }); }
    catch (e) { setResultado({ tipo: 'erro', msg: e.message }); }
  };

  const rodar = async (texto = sql) => {
    setAberta('');
    try { setResultado({ tipo: 'sql', ...(await api('/api/admin/banco/sql', { method: 'POST', body: { sql: texto } })) }); }
    catch (e) { setResultado({ tipo: 'erro', msg: e.message }); }
  };

  const baixar = async () => {
    try {
      const r = await fetch('/api/admin/banco/download', { headers: { Authorization: 'Bearer ' + sessaoEquipe.token() } });
      if (!r.ok) throw new Error('Não foi possível baixar o banco.');
      const url = URL.createObjectURL(await r.blob());
      const a = document.createElement('a'); a.href = url; a.download = 'sertao-carioca-copia.sql';
      document.body.appendChild(a); a.click(); a.remove(); URL.revokeObjectURL(url);
    } catch (e) { toast(e.message); }
  };

  return (
    <Painel ativo="banco">
      <div className="sec-linha" style={{ alignItems: 'center', flexWrap: 'wrap' }}>
        <h1 className="titulo-pagina" style={{ fontSize: 26 }}>Banco de dados</h1>
        <button type="button" className="btn contorno" onClick={baixar}>Baixar cópia do banco (.sql)</button>
      </div>
      {carregando ? <Carregando /> : erro ? <Aviso msg={erro.message} /> : (
        <>
          <p style={{ margin: 0 }} className="muted">
            Banco <b>MySQL {info.versao}</b> · <code>{info.banco}</code> em <code>{info.servidor}</code> (o mesmo que você vê no HeidiSQL).
            Tudo o que é feito no sistema (pedidos, pratos, textos) é gravado aqui. Esta área é somente leitura.
          </p>
          <h2 className="sec">Tabelas</h2>
          <div className="grade-tabelas">
            {info.tabelas.map((t) => (
              <button key={t.nome} type="button" className={`tabela-btn ${aberta === t.nome ? 'ativo' : ''}`} onClick={() => abrirTabela(t)}>
                <b>{t.nome}</b><span>{t.linhas} registro(s)</span>
              </button>
            ))}
          </div>
        </>
      )}
      <h2 className="sec">Consulta SQL</h2>
      <div className="acoes-linha">
        {EXEMPLOS.map(([t, s]) => <button key={t} type="button" className="chip" onClick={() => { setSql(s); rodar(s); }}>{t}</button>)}
      </div>
      <div className="campo">
        <label className="sr" htmlFor="sql">Consulta SQL</label>
        <textarea id="sql" className="sql" spellCheck={false} placeholder="SELECT * FROM pedidos;" value={sql} onChange={(e) => setSql(e.target.value)}
          onKeyDown={(e) => { if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') rodar(); }} />
      </div>
      <div><button type="button" className="btn" onClick={() => rodar()}>Executar consulta</button> <span className="pequeno muted">(ou Ctrl + Enter)</span></div>
      <div aria-live="polite">
        {resultado?.tipo === 'erro' && <Aviso msg={resultado.msg} />}
        {resultado?.tipo === 'tabela' && (
          <>
            <h3 style={{ margin: '0 0 6px' }}>Tabela <code>{resultado.info.nome}</code> <span className="muted pequeno">({resultado.info.linhas} registro(s); mostrando os 100 mais recentes)</span></h3>
            <p className="pequeno muted" style={{ margin: '0 0 10px' }}>
              Colunas: {resultado.info.colunas.map((c, n) => <span key={c.nome}>{n > 0 && ' · '}<code>{c.nome}</code> {c.tipo}{c.chave ? ' (chave)' : ''}</span>)}
            </p>
            <Tabela colunas={resultado.colunas} linhas={resultado.linhas} />
          </>
        )}
        {resultado?.tipo === 'sql' && (
          <>
            <p className="pequeno muted" style={{ margin: '0 0 8px' }}>{resultado.total} linha(s){resultado.cortado ? ' (mostrando as 500 primeiras)' : ''}</p>
            <Tabela colunas={resultado.colunas} linhas={resultado.linhas} />
          </>
        )}
      </div>
    </Painel>
  );
}
