import { api } from '../../lib/api.js';
import { useCarregar, useTitulo } from '../../lib/roteador.jsx';
import { Carregando, Icone, Tela, TelaErro, TopoVoltar } from '../../componentes/comuns.jsx';

const Linha = ({ icone, titulo, texto }) => (
  <div className="info-linha"><Icone n={icone} t={22} cor="#B5421F" /><div><b>{titulo}</b><div className="muted">{texto}</div></div></div>
);

export default function Local() {
  useTitulo('Localização');
  const { dados: r, erro, carregando } = useCarregar(() => api('/api/restaurante'));
  if (carregando) return <Carregando />;
  if (erro) return <TelaErro erro={erro} />;
  const q = encodeURIComponent(r.mapa_busca || r.endereco_nome || '');
  return (
    <Tela ativo="local">
      <TopoVoltar titulo="Localização" />
      <main className="conteudo">
        <iframe className="mapa" title={`Mapa da ${r.endereco_nome}`} loading="lazy" referrerPolicy="no-referrer-when-downgrade"
          src={`https://www.google.com/maps?q=${q}&output=embed`} />
        <a className="btn bloco" href={`https://www.google.com/maps/search/?api=1&query=${q}`} target="_blank" rel="noopener noreferrer">Abrir rota no mapa</a>
        <section className="caixa-tom" style={{ gap: 16 }}>
          <Linha icone="pin" titulo={r.endereco_nome} texto={r.endereco_linha} />
          <Linha icone="home" titulo="Como chegar" texto={r.referencia} />
          <Linha icone="relogio" titulo="Horário de funcionamento" texto={r.horario} />
          <Linha icone="fone" titulo="Telefone" texto={r.telefone} />
        </section>
      </main>
    </Tela>
  );
}
