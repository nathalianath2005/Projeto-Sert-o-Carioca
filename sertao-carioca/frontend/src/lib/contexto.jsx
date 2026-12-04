import { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';
import { guardar } from './api.js';

// ---------- Carrinho (fica salvo no navegador) ----------
const CtxCarrinho = createContext(null);

export function ProvedorCarrinho({ children }) {
  const [itens, setItens] = useState(() => {
    const l = guardar.ler('sc_carrinho', []);
    return Array.isArray(l) ? l : [];
  });

  const salvar = useCallback((fn) => {
    setItens((atual) => {
      const novo = typeof fn === 'function' ? fn(atual) : fn;
      guardar.gravar('sc_carrinho', novo);
      return novo;
    });
  }, []);

  const valor = useMemo(() => ({
    itens,
    salvar,
    quantidade: itens.reduce((s, i) => s + i.qtd, 0),
    adicionar: (id, qtd, obs = '') => salvar((l) => {
      const x = l.find((i) => i.id === id);
      if (x) return l.map((i) => (i.id === id ? { ...i, qtd: Math.min(50, i.qtd + qtd), obs: obs || i.obs } : i));
      return [...l, { id, qtd: Math.min(50, qtd), obs }];
    }),
    mudar: (id, d) => salvar((l) => l.map((i) => (i.id === id ? { ...i, qtd: Math.max(1, Math.min(50, i.qtd + d)) } : i))),
    remover: (id) => salvar((l) => l.filter((i) => i.id !== id)),
    limpar: () => salvar([]),
  }), [itens, salvar]);

  return <CtxCarrinho.Provider value={valor}>{children}</CtxCarrinho.Provider>;
}
export const useCarrinho = () => useContext(CtxCarrinho);

// ---------- Avisos rápidos ("toast") ----------
const CtxToast = createContext(() => {});

export function ProvedorToast({ children }) {
  const [msg, setMsg] = useState('');
  const timer = useRef();
  const mostrar = useCallback((m) => {
    setMsg(m);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => setMsg(''), 2600);
  }, []);
  return (
    <CtxToast.Provider value={mostrar}>
      {children}
      {msg && <div className="toast" role="status">{msg}</div>}
    </CtxToast.Provider>
  );
}
export const useToast = () => useContext(CtxToast);
