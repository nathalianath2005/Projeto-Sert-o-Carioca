import { useCallback } from 'react';
import { api } from '../../lib/api.js';
import { reais } from '../../lib/formato.js';
import { useCarregar, useIntervalo, useTitulo } from '../../lib/roteador.jsx';
import { Carregando, Icone, Tela, TelaErro, TopoVoltar } from '../../componentes/comuns.jsx';

const ETAPAS = [
  ['recebido', 'Pedido recebido', 'O restaurante já recebeu seu pedido.'],
  ['em_preparo', 'Em preparo', 'Estamos preparando com carinho.'],
  ['pronto', 'Pronto para retirar', 'Pode vir buscar no balcão!'],
  ['entregue', 'Retirado', 'Bom apetite!'],
];

function Etapas({ status }) {
  if (status === 'cancelado') {
    return <div className="msg-erro" role="status">Este pedido foi cancelado. Fale com o restaurante se tiver dúvidas.</div>;
  }
  const pos = ETAPAS.findIndex((e) => e[0] === status);
  return (
    <ol className="etapas">
      {ETAPAS.map(([id, titulo, texto], i) => {
        const feito = i < pos || status === 'entregue';
        const atual = !feito && i === pos;
        return (
          <li key={id} className={feito ? 'feito' : atual ? 'atual' : ''}>
            <span className="bola">{feito && <Icone n="check" t={16} cor="#fff" sw={3} />}</span>
            <span className="t"><b>{titulo}</b>{atual && <span className="muted pequeno">{texto}</span>}</span>
          </li>
        );
      })}
    </ol>
  );
}

export default function Acompanhar({ params: [codigo] }) {
  const req = useCarregar(() => api('/api/pedidos/' + encodeURIComponent(codigo)), [codigo]);
  const p = req.dados;
  useTitulo(p ? 'Pedido ' + p.codigo : 'Pedido');

  // Atualiza o status sozinho a cada 5 segundos enquanto o pedido não terminou
  const atualizar = useCallback(() => {
    api('/api/pedidos/' + encodeURIComponent(codigo)).then(req.setDados).catch(() => { /* tenta de novo */ });
  }, [codigo]); // eslint-disable-line react-hooks/exhaustive-deps
  useIntervalo(atualizar, 5000, !!p && !['entregue', 'cancelado'].includes(p.status));

  if (req.carregando && !p) return <Carregando />;
  if (req.erro) return <TelaErro erro={req.erro} />;

  return (
    <Tela ativo="historico">
      <TopoVoltar titulo={'Pedido ' + p.codigo} destino="#/meus-pedidos" />
      <main className="conteudo">
        <div className="msg-ok" role="status">Pedido confirmado, {p.nome_cliente.split(' ')[0]}!</div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 22 }}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6, textAlign: 'center' }}>
            <span className="muted">Código do seu pedido</span>
            <span className="codigo">{p.codigo}</span>
            <span className="pequeno muted">Mostre este código no balcão ao retirar.</span>
          </div>
          <section className="caixa-tom"><h2 className="sec" style={{ fontSize: 20 }}>Status do pedido</h2><Etapas status={p.status} /></section>
          <section className="resumo">
            <b>Itens</b>
            {p.itens.map((i, n) => <div key={n} className="l"><span>{i.quantidade}× {i.nome_prato}</span><span>{reais(i.preco_centavos * i.quantidade)}</span></div>)}
            <div className="l total"><span>Total</span><span>{reais(p.total_centavos)}</span></div>
            <span className="pequeno muted">Pagamento na retirada · {p.forma_pagamento}</span>
          </section>
        </div>
        <a className="btn contorno bloco" href="#/cardapio">Fazer outro pedido</a>
      </main>
    </Tela>
  );
}
