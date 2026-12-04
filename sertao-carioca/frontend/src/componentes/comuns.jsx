import { useCarrinho } from '../lib/contexto.jsx';

const P = {
  voltar: <path d="M15 5l-7 7 7 7" />,
  mais: <path d="M12 5v14M5 12h14" />,
  menos: <path d="M5 12h14" />,
  check: <path d="M5 12l5 5 9-10" />,
  busca: <><circle cx="11" cy="11" r="7" /><path d="M20 20l-4-4" /></>,
  home: <path d="M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z" />,
  cardapio: <path d="M5 3v7a3 3 0 0 0 3 3v8M8 3v7M11 3v7a3 3 0 0 1-3 3M18 21V3c-2.5 1-4 4-4 8 0 2 1 3 4 3" />,
  bolsa: <><path d="M5 8h14l-1 12H6z" /><path d="M9 8V6a3 3 0 0 1 6 0v2" /></>,
  pin: <><path d="M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z" /><circle cx="12" cy="10" r="2.5" /></>,
  relogio: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
  livro: <><path d="M3 5.5C5.5 4 9 4 12 6c3-2 6.5-2 9-.5V19c-2.5-1.5-6-1.5-9 .5-3-2-6.5-2-9-.5z" /><path d="M12 6v13.5" /></>,
  fone: <path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z" />,
};

export function Icone({ n, t = 24, cor = 'currentColor', sw = 2 }) {
  return (
    <svg width={t} height={t} viewBox="0 0 24 24" fill="none" stroke={cor} strokeWidth={sw}
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{P[n]}</svg>
  );
}

export const PratoSvg = ({ className, sw = 2 }) => (
  <svg className={className} viewBox="0 0 64 64" aria-hidden="true">
    <circle cx="32" cy="32" r="29" fill="#fff" fillOpacity=".75" />
    <circle cx="32" cy="32" r="20" fill="none" stroke="#fff" strokeWidth={sw} />
    <circle cx="32" cy="32" r="9" fill="#fff" fillOpacity=".85" />
  </svg>
);

// Foto do prato, ou a cor dele com um desenho de prato quando não há foto
export function Foto({ p, className = '' }) {
  if (p.imagem_url) return <img className={`foto ${className}`} src={p.imagem_url} alt={p.nome} loading="lazy" />;
  return (
    <div className={`foto ${className}`} style={{ background: p.cor }} role="img" aria-label={p.nome}>
      <PratoSvg />
    </div>
  );
}

export function Badge() {
  const { quantidade } = useCarrinho();
  if (!quantidade) return null;
  return <span className="badge">{quantidade}</span>;
}

const ITENS_NAV = [
  ['inicio', '#/', 'home', 'Início'],
  ['cardapio', '#/cardapio', 'cardapio', 'Cardápio'],
  ['pedido', '#/pedido', 'bolsa', 'Pedido'],
  ['local', '#/local', 'pin', 'Local'],
  ['historico', '#/meus-pedidos', 'relogio', 'Meus pedidos'],
];

export function Tela({ ativo, children }) {
  return (
    <div className="tela">
      {children}
      <nav className="nav" aria-label="Navegação principal">
        {ITENS_NAV.map(([id, href, icone, rotulo]) => (
          <a key={id} href={href} className={ativo === id ? 'ativo' : ''} aria-current={ativo === id ? 'page' : undefined}>
            <Icone n={icone} />{rotulo}{id === 'pedido' && <Badge />}
          </a>
        ))}
      </nav>
    </div>
  );
}

export function TopoVoltar({ titulo, destino = '#/' }) {
  return (
    <header className="topo">
      <a className="icone-btn" href={destino} aria-label="Voltar"><Icone n="voltar" sw={2.2} /></a>
      <h1>{titulo}</h1>
    </header>
  );
}

export const Carregando = () => <p className="carregando">Carregando…</p>;

export function TelaErro({ erro }) {
  return (
    <div className="tela">
      <main className="conteudo">
        <div className="msg-erro" role="alert">{erro?.message || String(erro)}</div>
        <a className="btn" href="#/">Voltar ao início</a>
      </main>
    </div>
  );
}

export function Aviso({ msg, tipo = 'erro' }) {
  if (!msg) return null;
  return <div className={`msg-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>{msg}</div>;
}

export function Stepper({ qtd, menos, mais, rotulo = '', pequeno = false }) {
  const t = pequeno ? 18 : 20;
  return (
    <div className="stepper">
      <button type="button" onClick={menos} aria-label={`Diminuir ${rotulo}`.trim()}><Icone n="menos" t={t} sw={2.6} /></button>
      <span className="qtd" aria-live="polite">{qtd}</span>
      <button type="button" className="mais-b" onClick={mais} aria-label={`Aumentar ${rotulo}`.trim()}><Icone n="mais" t={t} sw={2.6} /></button>
    </div>
  );
}
