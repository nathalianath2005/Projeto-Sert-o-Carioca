import { useState } from 'react';
import { api } from '../../lib/api.js';
import { reais } from '../../lib/formato.js';
import { navegar, useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { useCarrinho, useToast } from '../../lib/contexto.jsx';
import { Carregando, Icone, PratoSvg, Stepper, Tela, TelaErro } from '../../componentes/comuns.jsx';

export default function Prato({ params: [id] }) {
  const { dados: p, erro, carregando } = useCarregar(() => api('/api/pratos/' + id), [id]);
  const [qtd, setQtd] = useState(1);
  const [obs, setObs] = useState('');
  const carrinho = useCarrinho();
  const toast = useToast();
  useTitulo(p ? p.nome : 'Prato');
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;

  const adicionar = () => {
    carrinho.adicionar(p.id, qtd, obs.trim());
    toast('Adicionado ao pedido');
    navegar('#/pedido');
  };

  return (
    <Tela ativo="cardapio">
      <div className="prato-capa">
        {p.imagem_url
          ? <img src={p.imagem_url} alt={p.nome} />
          : <div className="foto" style={{ width: '100%', height: '100%', background: p.cor }} role="img" aria-label={p.nome}><PratoSvg className="plate" sw={1.5} /></div>}
        <a className="voltar" href="#/cardapio" aria-label="Voltar para o cardápio"><Icone n="voltar" sw={2.2} /></a>
      </div>
      <main className="prato-corpo">
        <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {!!p.destaque && <span className="selo">Destaque da casa</span>}
          <h1 className="titulo-pagina" style={{ fontSize: 28, lineHeight: 1.12 }}>{p.nome}</h1>
          <span className="preco" style={{ fontSize: 22 }}>{reais(p.preco_centavos)}</span>
          <p style={{ margin: 0, lineHeight: 1.5, color: '#4A352B' }}>{p.descricao}</p>
        </section>
        <section className="caixa-tom">
          <h2 className="sec" style={{ fontSize: 20 }}>Ingredientes</h2>
          {p.ingredientes.length
            ? <ul className="ingredientes">{p.ingredientes.map((i) => <li key={i}><Icone n="check" t={18} cor="#B5421F" sw={2.6} />{i}</li>)}</ul>
            : <p className="muted">Ingredientes não informados.</p>}
        </section>
        <div className="campo">
          <label htmlFor="obs">Alguma observação?</label>
          <textarea id="obs" rows={3} maxLength={200} placeholder="Ex.: sem cebola, molho à parte" value={obs} onChange={(e) => setObs(e.target.value)} />
        </div>
        <div className="sec-linha" style={{ alignItems: 'center' }}>
          <span style={{ fontWeight: 800 }}>Quantidade</span>
          <Stepper qtd={qtd} rotulo="quantidade" menos={() => setQtd((q) => Math.max(1, q - 1))} mais={() => setQtd((q) => Math.min(50, q + 1))} />
        </div>
        <button type="button" className="barra-btn" onClick={adicionar}>
          <span>Adicionar ao pedido</span><span>{reais(p.preco_centavos * qtd)}</span>
        </button>
      </main>
    </Tela>
  );
}
