import { useState } from 'react';
import { api } from '../../lib/api.js';
import { reais } from '../../lib/formato.js';
import { useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { useCarrinho } from '../../lib/contexto.jsx';
import { Carregando, Foto, Icone, Tela, TelaErro, TopoVoltar } from '../../componentes/comuns.jsx';

// O filtro continua o mesmo quando o cliente volta de um prato para o cardápio
let filtroSalvo = { cat: 0, q: '' };

function ItemPrato({ p }) {
  return (
    <a className="item-prato" href={`#/prato/${p.id}`}>
      <Foto p={p} />
      <div className="corpo">
        <span className="nome-prato">{p.nome}</span>
        <span className="desc">{p.descricao}</span>
        <span className="preco">{reais(p.preco_centavos)}</span>
      </div>
      <div className="mais" aria-hidden="true"><Icone n="mais" t={20} cor="#fff" sw={2.4} /></div>
    </a>
  );
}

export default function Cardapio() {
  useTitulo('Cardápio');
  const [filtro, setFiltroEstado] = useState(filtroSalvo);
  const setFiltro = (f) => { filtroSalvo = f; setFiltroEstado(f); };
  const { itens } = useCarrinho();
  const { dados, erro, carregando } = useCarregar(() => Promise.all([api('/api/pratos'), api('/api/categorias')]));
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;
  const [pratos, cats] = dados;

  const q = filtro.q.trim().toLowerCase();
  const lista = pratos.filter((p) => (!filtro.cat || p.categoria_id === filtro.cat)
    && (!q || `${p.nome} ${p.descricao}`.toLowerCase().includes(q)));

  const noCarrinho = itens.map((i) => ({ i, p: pratos.find((p) => p.id === i.id) })).filter((x) => x.p);
  const qtdC = noCarrinho.reduce((s, x) => s + x.i.qtd, 0);
  const totalC = noCarrinho.reduce((s, x) => s + x.i.qtd * x.p.preco_centavos, 0);

  return (
    <Tela ativo="cardapio">
      <TopoVoltar titulo="Cardápio" />
      <main className="conteudo" style={{ gap: 18 }}>
        <div className="busca">
          <Icone n="busca" t={20} cor="#6B5348" />
          <label className="sr" htmlFor="busca">Buscar prato</label>
          <input id="busca" type="search" placeholder="Buscar prato" autoComplete="off"
            value={filtro.q} onChange={(e) => setFiltro({ ...filtro, q: e.target.value })} />
        </div>
        <div className="chips" role="group" aria-label="Categorias">
          {[{ id: 0, nome: 'Todos' }, ...cats].map((c) => (
            <button key={c.id} type="button" className={`chip ${filtro.cat === c.id ? 'ativo' : ''}`}
              aria-pressed={filtro.cat === c.id} onClick={() => setFiltro({ ...filtro, cat: c.id })}>{c.nome}</button>
          ))}
        </div>
        <div className="lista-pratos">
          {!lista.length && <div className="vazio">Nenhum prato encontrado.</div>}
          {cats.filter((c) => lista.some((p) => p.categoria_id === c.id)).map((c) => (
            <section key={c.id} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <h2 className="sec">{c.nome}</h2>
              {lista.filter((p) => p.categoria_id === c.id).map((p) => <ItemPrato key={p.id} p={p} />)}
            </section>
          ))}
        </div>
        {qtdC > 0 && (
          <div className="fixo-carrinho">
            <a className="barra-btn escuro" href="#/pedido">
              <span>Ver pedido · {qtdC} {qtdC === 1 ? 'item' : 'itens'}</span><span className="v">{reais(totalC)}</span>
            </a>
          </div>
        )}
      </main>
    </Tela>
  );
}
