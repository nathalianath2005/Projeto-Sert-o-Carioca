// Comunicação com o servidor (server.js) e armazenamento no navegador.

const memoria = {};

// localStorage com plano B em memória (alguns navegadores bloqueiam o armazenamento)
export const guardar = {
  ler(k, padrao) {
    try {
      const v = localStorage.getItem(k);
      if (v !== null) return JSON.parse(v);
    } catch { /* usa memória */ }
    return k in memoria ? memoria[k] : padrao;
  },
  gravar(k, v) {
    memoria[k] = v;
    try { localStorage.setItem(k, JSON.stringify(v)); } catch { /* sem localStorage */ }
  },
};

// Identifica este aparelho (para a tela "Meus pedidos")
export function tokenCliente() {
  let t = guardar.ler('sc_token', null);
  if (!t) {
    t = crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random().toString(16).slice(2);
    guardar.gravar('sc_token', t);
  }
  return t;
}

// Sessão do Painel da equipe (some ao fechar a aba)
export const sessaoEquipe = {
  token() {
    try { return sessionStorage.getItem('sc_equipe') || memoria.eq || ''; } catch { return memoria.eq || ''; }
  },
  definir(t) {
    memoria.eq = t;
    try { t ? sessionStorage.setItem('sc_equipe', t) : sessionStorage.removeItem('sc_equipe'); } catch { /* ignora */ }
  },
};

export async function api(url, opc = {}) {
  const cab = {};
  if (opc.body !== undefined) cab['Content-Type'] = 'application/json';
  const tk = sessaoEquipe.token();
  if (tk) cab.Authorization = 'Bearer ' + tk;
  let r;
  try {
    r = await fetch(url, {
      method: opc.method || 'GET',
      headers: cab,
      body: opc.body !== undefined ? JSON.stringify(opc.body) : undefined,
    });
  } catch {
    throw new Error('Não foi possível falar com o servidor. Ele está ligado?');
  }
  let dados = null;
  try { dados = await r.json(); } catch { /* sem corpo */ }
  if (!r.ok) {
    if (r.status === 401 && url.startsWith('/api/admin')) {
      sessaoEquipe.definir('');
      location.hash = '#/equipe';
    }
    throw new Error((dados && dados.erro) || `Erro inesperado (${r.status}).`);
  }
  return dados;
}
