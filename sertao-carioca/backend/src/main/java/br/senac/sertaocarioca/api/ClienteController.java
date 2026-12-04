package br.senac.sertaocarioca.api;

import br.senac.sertaocarioca.util.Validacao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Rotas públicas usadas pelas telas do cliente. */
@RestController
@RequestMapping("/api")
public class ClienteController {

    private final CardapioService cardapio;
    private final PedidoService pedidos;

    public ClienteController(CardapioService cardapio, PedidoService pedidos) {
        this.cardapio = cardapio;
        this.pedidos = pedidos;
    }

    @GetMapping("/restaurante")
    public Map<String, Object> restaurante() { return cardapio.configuracoes(); }

    @GetMapping("/categorias")
    public List<Map<String, Object>> categorias() { return cardapio.categorias(); }

    @GetMapping("/pratos")
    public List<Map<String, Object>> pratos() { return cardapio.pratosAtivos(); }

    @GetMapping("/mais-pedidos")
    public List<Map<String, Object>> maisPedidos() { return cardapio.maisPedidos(); }

    @GetMapping("/pratos/{id}")
    public Map<String, Object> prato(@PathVariable String id) { return cardapio.prato(id, true); }

    @PostMapping("/pedidos")
    public Map<String, Object> criarPedido(@RequestBody(required = false) Map<String, Object> corpo) {
        return pedidos.criar(Validacao.corpo(corpo));
    }

    @GetMapping("/pedidos/{codigo}")
    public Map<String, Object> pedido(@PathVariable String codigo) { return pedidos.buscarPorCodigo(codigo); }

    @GetMapping("/meus-pedidos")
    public List<Map<String, Object>> meusPedidos(@RequestParam(required = false) String token) { return pedidos.doAparelho(token); }
}
