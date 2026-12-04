import { api } from '../../lib/api.js';
import { reais } from '../../lib/formato.js';
import { useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { Badge, Carregando, Foto, Icone, Tela, TelaErro } from '../../componentes/comuns.jsx';

const Atalho = ({ href, icone, texto }) => (
  <a className="atalho" href={href}><Icone n={icone} t={26} cor="#B5421F" />{texto}</a>
);

export default function Inicio() {
  useTitulo('');
  const { dados, erro, carregando } = useCarregar(() => Promise.all([api('/api/restaurante'), api('/api/mais-pedidos')]));
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;
  const [r, mais] = dados;
  const texto1 = r.historia_texto1 || '';
  const resumo = texto1.length > 190 ? texto1.slice(0, 187).trimEnd() + '…' : texto1;

  return (
    <Tela ativo="inicio">
      <header className="topo-marca">
        <div><div className="nome">{r.nome}</div><div className="sub">{r.endereco_nome} · Rio de Janeiro</div></div>
        <a className="icone-btn" href="#/pedido" aria-label="Ver meu pedido"><Icone n="bolsa" /><Badge /></a>
      </header>
      <main className="conteudo">
        <section className="hero">
          <div className="sol1" aria-hidden="true" /><div className="sol2" aria-hidden="true" />
          <span className="eyebrow">Comida nordestina</span>
          <h1>{r.slogan}</h1>
          <p>Conheça nossa história, escolha seus pratos e faça seu pedido pelo celular.</p>
          <div className="acoes">
            <a className="btn sol" href="#/cardapio">Fazer pedido</a>
            <a className="btn branco-contorno" href="#/historia">Nossa história</a>
          </div>
        </section>
        <nav className="atalhos" aria-label="Atalhos">
          <Atalho href="#/historia" icone="livro" texto="História" />
          <Atalho href="#/cardapio" icone="cardapio" texto="Cardápio" />
          <Atalho href="#/local" icone="pin" texto="Localização" />
          <Atalho href="#/meus-pedidos" icone="relogio" texto="Pedidos" />
        </nav>
        {mais.length > 0 && (
          <section>
            <div className="sec-linha"><h2 className="sec">Pratos mais pedidos</h2><a className="link-marca" href="#/cardapio">Ver tudo</a></div>
            <div className="carrossel" style={{ marginTop: 12 }}>
              {mais.map((p) => (
                <a key={p.id} className="cartao-prato" href={`#/prato/${p.id}`}>
                  <Foto p={p} />
                  <div className="info"><span className="nome-prato">{p.nome}</span><span className="preco">{reais(p.preco_centavos)}</span></div>
                </a>
              ))}
            </div>
          </section>
        )}
        <section className="caixa-tom">
          <h2 className="sec">{r.historia_titulo1}</h2><p>{resumo}</p>
          <a className="link-marca" href="#/historia">Ler a história completa</a>
        </section>
        <section>
          <h2 className="sec" style={{ marginBottom: 12 }}>Onde estamos</h2>
          <a className="caixa-tom" href="#/local" style={{ gap: 4 }}><b>{r.endereco_nome}</b><span className="muted">{r.endereco_linha}</span></a>
        </section>
      </main>
    </Tela>
  );
}
