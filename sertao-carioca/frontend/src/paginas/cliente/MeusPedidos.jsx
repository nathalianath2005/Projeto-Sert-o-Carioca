import { api, tokenCliente } from '../../lib/api.js';
import { STATUS_NOME, fmtData, reais } from '../../lib/formato.js';
import { navegar, useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { useCarrinho, useToast } from '../../lib/contexto.jsx';
import { Carregando, Tela, TelaErro, TopoVoltar } from '../../componentes/comuns.jsx';

export default function MeusPedidos() {
  useTitulo('Meus pedidos');
  const { dados: pedidos, erro, carregando } = useCarregar(() => api('/api/meus-pedidos?token=' + encodeURIComponent(tokenCliente())));
  const carrinho = useCarrinho();
  const toast = useToast();
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;

  const repetir = (p) => {
    p.itens.forEach((i) => carrinho.adicionar(i.prato_id, i.quantidade, ''));
    toast('Itens adicionados ao pedido');
    navegar('#/pedido');
  };

  return (
    <Tela ativo="historico">
      <TopoVoltar titulo="Meus pedidos" />
      <main className="conteudo">
        {pedidos.length ? pedidos.map((p) => (
          <div key={p.codigo} className="pedido-card">
            <div className="topo-card"><b>{p.codigo}</b><span className={`pill ${p.status}`}>{STATUS_NOME[p.status]}</span></div>
            <span className="pequeno muted">{fmtData(p.criado_em)} · {reais(p.total_centavos)}</span>
            <ul>{p.itens.map((i, n) => <li key={n}>{i.quantidade}× {i.nome_prato}</li>)}</ul>
            <div className="acoes-linha">
              <a className="btn contorno pequeno" href={`#/acompanhar/${p.codigo}`}>Acompanhar</a>
              <button type="button" className="btn pequeno" onClick={() => repetir(p)}>Repetir pedido</button>
            </div>
          </div>
        )) : (
          <div className="vazio">Você ainda não fez nenhum pedido neste aparelho.<br /><br /><a className="btn" href="#/cardapio">Ver o cardápio</a></div>
        )}
        <p className="pequeno muted">Os pedidos ficam salvos no banco de dados e ligados a este aparelho.</p>
      </main>
    </Tela>
  );
}
