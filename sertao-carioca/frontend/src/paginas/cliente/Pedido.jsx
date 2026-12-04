import { useEffect, useState } from 'react';
import { api, guardar, tokenCliente } from '../../lib/api.js';
import { PAGAMENTOS, reais } from '../../lib/formato.js';
import { navegar, useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { useCarrinho, useToast } from '../../lib/contexto.jsx';
import { Aviso, Carregando, Foto, Stepper, Tela, TelaErro, TopoVoltar } from '../../componentes/comuns.jsx';

// Junta o carrinho (navegador) com os pratos do banco e tira o que não existe mais
function useCarrinhoDetalhado() {
  const carrinho = useCarrinho();
  const toast = useToast();
  const req = useCarregar(() => api('/api/pratos'));
  const pratos = req.dados;

  useEffect(() => {
    if (!pratos) return;
    const validos = carrinho.itens.filter((i) => pratos.some((p) => p.id === i.id));
    if (validos.length !== carrinho.itens.length) {
      carrinho.salvar(validos);
      toast('Alguns itens não estão mais disponíveis e foram removidos.');
    }
  }, [pratos]); // eslint-disable-line react-hooks/exhaustive-deps

  const linhas = pratos
    ? carrinho.itens.map((i) => ({ i, p: pratos.find((p) => p.id === i.id) })).filter((l) => l.p)
    : [];
  const total = linhas.reduce((s, l) => s + l.p.preco_centavos * l.i.qtd, 0);
  return { ...req, carrinho, linhas, total };
}

export function MeuPedido() {
  useTitulo('Meu pedido');
  const { carregando, erro, carrinho, linhas, total } = useCarrinhoDetalhado();
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;

  return (
    <Tela ativo="pedido">
      <TopoVoltar titulo="Meu pedido" destino="#/cardapio" />
      <main className="conteudo">
        {linhas.length ? (
          <>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {linhas.map(({ p, i }) => (
                <div key={p.id} className="linha-carrinho">
                  <Foto p={p} />
                  <div className="corpo">
                    <span className="nome-prato">{p.nome}</span>
                    {i.obs && <span className="pequeno muted">Obs.: {i.obs}</span>}
                    <span className="preco">{reais(p.preco_centavos * i.qtd)}</span>
                    <button type="button" className="remover" onClick={() => carrinho.remover(p.id)}>Remover</button>
                  </div>
                  <Stepper pequeno qtd={i.qtd} rotulo={p.nome} menos={() => carrinho.mudar(p.id, -1)} mais={() => carrinho.mudar(p.id, 1)} />
                </div>
              ))}
            </div>
            <div className="resumo">
              <div className="l"><span>Subtotal</span><span>{reais(total)}</span></div>
              <div className="l total"><span>Total</span><span>{reais(total)}</span></div>
              <span className="pequeno muted">Pagamento na retirada, no balcão do restaurante.</span>
            </div>
            <a className="barra-btn" href="#/finalizar"><span>Finalizar pedido</span><span>{reais(total)}</span></a>
            <button type="button" className="remover" style={{ alignSelf: 'center' }} onClick={carrinho.limpar}>Esvaziar pedido</button>
          </>
        ) : (
          <div className="vazio">Seu pedido está vazio.<br /><br /><a className="btn" href="#/cardapio">Ver o cardápio</a></div>
        )}
      </main>
    </Tela>
  );
}

export function Finalizar() {
  useTitulo('Finalizar pedido');
  const { carregando, erro, carrinho, linhas, total } = useCarrinhoDetalhado();
  const contato = guardar.ler('sc_contato', { nome: '', telefone: '' });
  const [form, setForm] = useState({ nome: contato.nome || '', telefone: contato.telefone || '', pagamento: 'Pix', observacao: '' });
  const [aviso, setAviso] = useState('');
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    if (!carregando && !erro && !linhas.length && !enviando) navegar('#/pedido');
  }, [carregando, erro, linhas.length, enviando]);

  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;
  if (!linhas.length) return <Carregando />;

  const campo = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const enviar = async (e) => {
    e.preventDefault();
    setAviso('');
    if (!form.nome.trim()) { setAviso('Nome é obrigatório.'); return; }
    setEnviando(true);
    try {
      const nome = form.nome.trim(); const telefone = form.telefone.trim();
      guardar.gravar('sc_contato', { nome, telefone });
      const r = await api('/api/pedidos', {
        method: 'POST',
        body: {
          nome, telefone, pagamento: form.pagamento, observacao: form.observacao.trim(), cliente_token: tokenCliente(),
          itens: linhas.map(({ i }) => ({ prato_id: i.id, quantidade: i.qtd, observacao: i.obs })),
        },
      });
      navegar('#/acompanhar/' + r.codigo);
      carrinho.limpar();
    } catch (err) {
      setAviso(err.message);
      setEnviando(false);
    }
  };

  return (
    <Tela ativo="pedido">
      <TopoVoltar titulo="Finalizar pedido" destino="#/pedido" />
      <main className="conteudo">
        <form onSubmit={enviar} style={{ display: 'flex', flexDirection: 'column', gap: 18 }} noValidate>
          <div className="resumo">
            <b>Resumo do pedido</b>
            {linhas.map(({ p, i }) => <div key={p.id} className="l"><span>{i.qtd}× {p.nome}</span><span>{reais(p.preco_centavos * i.qtd)}</span></div>)}
            <div className="l total"><span>Total</span><span>{reais(total)}</span></div>
          </div>
          <div className="campo">
            <label htmlFor="nome">Seu nome</label>
            <input id="nome" type="text" required maxLength={80} autoComplete="name" value={form.nome} onChange={campo('nome')} />
          </div>
          <div className="campo">
            <label htmlFor="tel">Telefone (opcional)</label>
            <input id="tel" type="tel" maxLength={20} autoComplete="tel" placeholder="(21) 90000-0000" value={form.telefone} onChange={campo('telefone')} />
          </div>
          <div className="campo" role="radiogroup" aria-labelledby="pg">
            <span className="rotulo" id="pg">Forma de pagamento (na retirada)</span>
            <div className="opcoes">
              {PAGAMENTOS.map((v) => (
                <label key={v} className="opcao">
                  <input type="radio" name="pagamento" value={v} checked={form.pagamento === v} onChange={campo('pagamento')} /><span>{v}</span>
                </label>
              ))}
            </div>
          </div>
          <div className="campo">
            <label htmlFor="ob">Observação para o restaurante (opcional)</label>
            <textarea id="ob" maxLength={300} rows={3} value={form.observacao} onChange={campo('observacao')} />
          </div>
          <Aviso msg={aviso} />
          <button type="submit" className="barra-btn" disabled={enviando}>
            <span>{enviando ? 'Enviando…' : 'Confirmar pedido'}</span><span>{reais(total)}</span>
          </button>
        </form>
      </main>
    </Tela>
  );
}
