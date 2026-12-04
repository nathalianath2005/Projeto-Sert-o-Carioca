export const reais = (centavos) =>
  (Number(centavos || 0) / 100).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });

// "2026-12-03 14:05:00" -> "03/12 14:05"
export const fmtData = (s) => {
  const m = /^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})/.exec(s || '');
  return m ? `${m[3]}/${m[2]} ${m[4]}:${m[5]}` : (s || '');
};

export const STATUS_NOME = {
  recebido: 'Recebido',
  em_preparo: 'Em preparo',
  pronto: 'Pronto para retirar',
  entregue: 'Retirado',
  cancelado: 'Cancelado',
};

export const PAGAMENTOS = ['Pix', 'Cartão', 'Dinheiro'];
