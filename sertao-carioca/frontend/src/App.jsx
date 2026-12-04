import { useEffect } from 'react';
import { combinar, navegar, useCaminho } from './lib/roteador.jsx';
import Inicio from './paginas/cliente/Inicio.jsx';
import Historia from './paginas/cliente/Historia.jsx';
import Cardapio from './paginas/cliente/Cardapio.jsx';
import Prato from './paginas/cliente/Prato.jsx';
import { Finalizar, MeuPedido } from './paginas/cliente/Pedido.jsx';
import Acompanhar from './paginas/cliente/Acompanhar.jsx';
import Local from './paginas/cliente/Local.jsx';
import MeusPedidos from './paginas/cliente/MeusPedidos.jsx';
import { Login } from './paginas/equipe/Painel.jsx';
import PedidosEquipe from './paginas/equipe/Pedidos.jsx';
import { CardapioEquipe, PratoEquipe } from './paginas/equipe/CardapioEquipe.jsx';
import Restaurante from './paginas/equipe/Restaurante.jsx';
import Banco from './paginas/equipe/Banco.jsx';
import Conta from './paginas/equipe/Conta.jsx';

// Mesmos endereços da versão anterior
const ROTAS = [
  [/^\/$/, Inicio],
  [/^\/historia$/, Historia],
  [/^\/cardapio$/, Cardapio],
  [/^\/prato\/(\d+)$/, Prato],
  [/^\/pedido$/, MeuPedido],
  [/^\/finalizar$/, Finalizar],
  [/^\/acompanhar\/([\w-]+)$/, Acompanhar],
  [/^\/local$/, Local],
  [/^\/meus-pedidos$/, MeusPedidos],
  [/^\/equipe$/, Login],
  [/^\/equipe\/pedidos$/, PedidosEquipe],
  [/^\/equipe\/cardapio$/, CardapioEquipe],
  [/^\/equipe\/prato\/(novo|\d+)$/, PratoEquipe],
  [/^\/equipe\/restaurante$/, Restaurante],
  [/^\/equipe\/banco$/, Banco],
  [/^\/equipe\/conta$/, Conta],
];

export default function App() {
  const caminho = useCaminho();
  const [Pagina, params] = combinar(ROTAS, caminho);

  useEffect(() => { window.scrollTo(0, 0); }, [caminho]);
  useEffect(() => { if (!Pagina) navegar('#/'); }, [Pagina]);

  if (!Pagina) return null;
  // "key" faz a tela recomeçar do zero quando o endereço muda
  return <Pagina key={caminho} params={params} />;
}
