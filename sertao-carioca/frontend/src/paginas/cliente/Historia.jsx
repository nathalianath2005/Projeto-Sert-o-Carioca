import { api } from '../../lib/api.js';
import { useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { Carregando, Tela, TelaErro, TopoVoltar } from '../../componentes/comuns.jsx';

const paragrafo = { lineHeight: 1.55, color: '#4A352B' };

export default function Historia() {
  useTitulo('Nossa história');
  const { dados: r, erro, carregando } = useCarregar(() => api('/api/restaurante'));
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;
  return (
    <Tela ativo="inicio">
      <TopoVoltar titulo="Nossa história" />
      <main className="conteudo">
        <div className="hero" style={{ minHeight: 150, justifyContent: 'flex-end' }}>
          <div className="sol1" aria-hidden="true" /><div className="sol2" aria-hidden="true" />
          <span className="eyebrow">{r.nome}</span><h1 style={{ fontSize: 26 }}>{r.slogan}</h1>
        </div>
        <section><h2 className="sec" style={{ marginBottom: 8 }}>{r.historia_titulo1}</h2><p style={paragrafo}>{r.historia_texto1}</p></section>
        <section className="caixa-tom"><h2 className="sec">{r.historia_titulo2}</h2><p>{r.historia_texto2}</p></section>
        <section><h2 className="sec" style={{ marginBottom: 8 }}>{r.historia_titulo3}</h2><p style={paragrafo}>{r.historia_texto3}</p></section>
        <a className="btn bloco" href="#/cardapio">Ver o cardápio</a>
      </main>
    </Tela>
  );
}
