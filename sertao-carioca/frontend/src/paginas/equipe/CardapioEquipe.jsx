import { useState } from 'react';
import { api } from '../../lib/api.js';
import { reais } from '../../lib/formato.js';
import { navegar, useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { useToast } from '../../lib/contexto.jsx';
import { Aviso, Carregando, Foto } from '../../componentes/comuns.jsx';
import { Painel } from './Painel.jsx';

export function CardapioEquipe() {
  useTitulo('Cardápio · Equipe');
  const toast = useToast();
  const { dados: pratos, erro, carregando, recarregar } = useCarregar(() => api('/api/admin/pratos'));

  const alternar = async (p) => {
    try {
      await api('/api/admin/pratos/' + p.id, { method: 'PATCH', body: { ativo: !p.ativo } });
      toast(p.ativo ? 'Prato escondido do cardápio' : 'Prato ativado');
      recarregar();
    } catch (e) { toast(e.message); }
  };

  return (
    <Painel ativo="cardapio">
      <div className="sec-linha" style={{ alignItems: 'center', flexWrap: 'wrap' }}>
        <h1 className="titulo-pagina" style={{ fontSize: 26 }}>Cardápio</h1>
        <a className="btn" href="#/equipe/prato/novo">+ Novo prato</a>
      </div>
      {carregando && !pratos && <Carregando />}
      <Aviso msg={erro?.message} />
      {pratos && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {pratos.map((p) => (
            <div key={p.id} className={`prato-staff ${p.ativo ? '' : 'inativo'}`}>
              <Foto p={p} />
              <div className="corpo">
                <b>{p.nome}</b> {!!p.destaque && <span className="pill">Destaque</span>} {!p.ativo && <span className="pill cancelado">Escondido</span>}
                <div className="pequeno muted">{p.categoria} · {reais(p.preco_centavos)} · {p.vendidos} vendido(s)</div>
              </div>
              <div className="acoes-linha">
                <a className="btn contorno pequeno" href={`#/equipe/prato/${p.id}`}>Editar</a>
                <button type="button" className={`btn pequeno ${p.ativo ? 'contorno' : ''}`} onClick={() => alternar(p)}>{p.ativo ? 'Desativar' : 'Ativar'}</button>
              </div>
            </div>
          ))}
        </div>
      )}
    </Painel>
  );
}

const NOVO = { nome: '', descricao: '', preco: '', categoria_id: '', cor: '#C98A5B', destaque: false, ativo: true, imagem_url: '', ingredientes: '' };

function FormPrato({ id, cats, inicial }) {
  const toast = useToast();
  const [f, setF] = useState(inicial);
  const [aviso, setAviso] = useState('');
  const [salvando, setSalvando] = useState(false);
  const campo = (k) => (e) => setF({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  const enviarFoto = (e) => {
    const arq = e.target.files[0]; e.target.value = '';
    if (!arq) return;
    setAviso('');
    if (arq.size > 4_000_000) { setAviso('A imagem deve ter no máximo 4 MB.'); return; }
    const leitor = new FileReader();
    leitor.onload = async () => {
      try {
        const r = await api('/api/admin/upload', { method: 'POST', body: { dados: leitor.result } });
        setF((x) => ({ ...x, imagem_url: r.url }));
        toast('Foto enviada');
      } catch (err) { setAviso(err.message); }
    };
    leitor.readAsDataURL(arq);
  };

  const salvar = async (e) => {
    e.preventDefault();
    setAviso(''); setSalvando(true);
    const body = {
      ...f,
      imagem_url: f.imagem_url || null,
      ingredientes: f.ingredientes.split(/\r?\n|,/).map((s) => s.trim()).filter(Boolean),
    };
    try {
      await api(id ? '/api/admin/pratos/' + id : '/api/admin/pratos', { method: id ? 'PUT' : 'POST', body });
      toast('Prato salvo');
      navegar('#/equipe/cardapio');
    } catch (err) { setAviso(err.message); setSalvando(false); }
  };

  const apagar = async () => {
    if (!window.confirm('Apagar este prato definitivamente?')) return;
    try { await api('/api/admin/pratos/' + id, { method: 'DELETE' }); toast('Prato apagado'); navegar('#/equipe/cardapio'); }
    catch (err) { setAviso(err.message); }
  };

  const linhaCheck = { display: 'flex', gap: 10, alignItems: 'center', minHeight: 44 };
  return (
    <form onSubmit={salvar} style={{ display: 'flex', flexDirection: 'column', gap: 18, maxWidth: 640 }} noValidate>
      <div className="campo"><label htmlFor="nome">Nome do prato</label><input id="nome" type="text" maxLength={80} required value={f.nome} onChange={campo('nome')} /></div>
      <div className="grade-2">
        <div className="campo"><label htmlFor="cat">Categoria</label>
          <select id="cat" value={f.categoria_id} onChange={campo('categoria_id')}>{cats.map((c) => <option key={c.id} value={c.id}>{c.nome}</option>)}</select></div>
        <div className="campo"><label htmlFor="preco">Preço (R$)</label><input id="preco" type="text" inputMode="decimal" required placeholder="58,90" value={f.preco} onChange={campo('preco')} /></div>
      </div>
      <div className="campo"><label htmlFor="desc">Descrição</label><textarea id="desc" maxLength={300} rows={3} value={f.descricao} onChange={campo('descricao')} /></div>
      <div className="campo"><label htmlFor="ing">Ingredientes</label><textarea id="ing" rows={6} value={f.ingredientes} onChange={campo('ingredientes')} />
        <span className="dica">Um ingrediente por linha. Aparecem na tela de detalhes do prato.</span></div>
      <div className="campo"><span className="rotulo">Foto do prato</span>
        {f.imagem_url && <img className="foto-previa" alt="Prévia da foto" src={f.imagem_url} />}
        <div className="acoes-linha">
          <label className="btn contorno pequeno" style={{ cursor: 'pointer' }}>Escolher foto
            <input className="sr" type="file" accept="image/png,image/jpeg,image/webp" onChange={enviarFoto} /></label>
          {f.imagem_url && <button type="button" className="btn perigo pequeno" onClick={() => setF({ ...f, imagem_url: '' })}>Remover foto</button>}
        </div>
        <span className="dica">PNG, JPG ou WEBP de até 4 MB. Sem foto, o cardápio usa a cor abaixo.</span></div>
      <div className="campo"><label htmlFor="cor">Cor (quando não há foto)</label>
        <input id="cor" type="color" value={f.cor} onChange={campo('cor')} style={{ width: 70, height: 44, padding: 2, border: '1px solid #D9B9A6', borderRadius: 10 }} /></div>
      <label style={linhaCheck}><input type="checkbox" checked={f.destaque} onChange={campo('destaque')} /> Prato de destaque da casa</label>
      <label style={linhaCheck}><input type="checkbox" checked={f.ativo} onChange={campo('ativo')} /> Aparece no cardápio</label>
      <Aviso msg={aviso} />
      <div className="acoes-linha">
        <button className="btn" type="submit" disabled={salvando}>{salvando ? 'Salvando…' : 'Salvar prato'}</button>
        {id && <button type="button" className="btn perigo" onClick={apagar}>Apagar prato</button>}
      </div>
    </form>
  );
}

export function PratoEquipe({ params: [idParam] }) {
  const id = idParam === 'novo' ? null : idParam;
  useTitulo('Prato · Equipe');
  const { dados, erro, carregando } = useCarregar(
    () => Promise.all([api('/api/categorias'), id ? api('/api/admin/pratos/' + id) : null]), [id]);

  let conteudo = <Carregando />;
  if (erro) conteudo = <Aviso msg={erro.message} />;
  else if (!carregando && dados) {
    const [cats, p] = dados;
    const inicial = p ? {
      nome: p.nome, descricao: p.descricao || '', preco: (p.preco_centavos / 100).toFixed(2).replace('.', ','),
      categoria_id: String(p.categoria_id), cor: p.cor || '#C98A5B', destaque: !!p.destaque, ativo: !!p.ativo,
      imagem_url: p.imagem_url || '', ingredientes: p.ingredientes.join('\n'),
    } : { ...NOVO, categoria_id: cats[0] ? String(cats[0].id) : '' };
    conteudo = <FormPrato key={id || 'novo'} id={id} cats={cats} inicial={inicial} />;
  }

  return (
    <Painel ativo="cardapio">
      <div className="sec-linha" style={{ alignItems: 'center' }}>
        <h1 className="titulo-pagina" style={{ fontSize: 26 }}>{id ? 'Editar prato' : 'Novo prato'}</h1>
        <a className="link-marca" href="#/equipe/cardapio">← Voltar</a>
      </div>
      {conteudo}
    </Painel>
  );
}
