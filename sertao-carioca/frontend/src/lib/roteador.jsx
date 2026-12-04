import { useEffect, useState, useSyncExternalStore } from 'react';

// Roteador simples por "#/" (mantém os mesmos endereços da versão anterior, ex.: #/equipe)
const assinar = (fn) => { window.addEventListener('hashchange', fn); return () => window.removeEventListener('hashchange', fn); };
const caminhoAtual = () => (location.hash || '#/').replace(/^#/, '') || '/';

export function useCaminho() {
  return useSyncExternalStore(assinar, caminhoAtual, () => '/');
}

export function navegar(hash) {
  if (location.hash === hash) window.dispatchEvent(new HashChangeEvent('hashchange'));
  else location.hash = hash;
}

// Encontra a rota que combina com o caminho e devolve [Componente, parâmetros]
export function combinar(rotas, caminho) {
  for (const [regex, Comp] of rotas) {
    const m = regex.exec(caminho);
    if (m) return [Comp, m.slice(1).map(decodeURIComponent)];
  }
  return [null, []];
}

export function useTitulo(titulo) {
  useEffect(() => {
    document.title = (titulo ? titulo + ' · ' : '') + 'Sertão Carioca';
  }, [titulo]);
}

// Carrega dados da API. Devolve { dados, erro, carregando, recarregar, setDados }
export function useCarregar(fn, deps = []) {
  const [estado, setEstado] = useState({ dados: null, erro: null, carregando: true });
  const [versao, setVersao] = useState(0);
  useEffect(() => {
    let vivo = true;
    setEstado((e) => ({ ...e, carregando: true, erro: null }));
    Promise.resolve()
      .then(fn)
      .then((dados) => { if (vivo) setEstado({ dados, erro: null, carregando: false }); })
      .catch((erro) => { if (vivo) setEstado({ dados: null, erro, carregando: false }); });
    return () => { vivo = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, versao]);
  return {
    ...estado,
    recarregar: () => setVersao((v) => v + 1),
    setDados: (d) => setEstado((e) => ({ ...e, dados: typeof d === 'function' ? d(e.dados) : d })),
  };
}

// Repete uma função a cada "ms" milissegundos enquanto a tela estiver aberta
export function useIntervalo(fn, ms, ativo = true) {
  useEffect(() => {
    if (!ativo) return undefined;
    const id = setInterval(fn, ms);
    return () => clearInterval(id);
  }, [fn, ms, ativo]);
}
