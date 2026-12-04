package br.senac.sertaocarioca.api;

import br.senac.sertaocarioca.banco.Db;
import br.senac.sertaocarioca.erro.ErroHttp;
import br.senac.sertaocarioca.util.Validacao;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pedidos: criação pelo cliente, acompanhamento e mudança de status pela equipe. */
@Service
public class PedidoService {

    public static final List<String> STATUS = List.of("recebido", "em_preparo", "pronto", "entregue", "cancelado");
    private static final List<String> PAGAMENTOS = List.of("Pix", "Cartão", "Dinheiro");
    private static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    private final Db db;
    private final SecureRandom aleatorio = new SecureRandom();

    public PedidoService(Db db) { this.db = db; }

    private String gerarCodigo() {
        StringBuilder c = new StringBuilder("SC-");
        for (int i = 0; i < 4; i++) c.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
        return c.toString();
    }

    private record Linha(Map<String, Object> prato, int qtd, String obs) {}

    /** Tudo é gravado junto (pedido + itens) ou nada é gravado. */
    @Transactional
    public Map<String, Object> criar(Map<String, Object> b) {
        String nome = Validacao.texto(b.get("nome"), 80, true, "Nome");
        String telefone = Validacao.texto(b.get("telefone"), 20);
        if (!telefone.isEmpty() && !telefone.matches("[\\d\\s()+-]{8,20}")) throw new ErroHttp(400, "Telefone inválido.");
        Object pg = b.get("pagamento");
        if (!(pg instanceof String pagamento) || !PAGAMENTOS.contains(pagamento)) throw new ErroHttp(400, "Escolha a forma de pagamento.");
        String token = Validacao.texto(b.get("cliente_token"), 64, true, "Identificação do aparelho");
        String observacao = Validacao.texto(b.get("observacao"), 300);
        if (!(b.get("itens") instanceof List<?> itens) || itens.isEmpty()) throw new ErroHttp(400, "O pedido está vazio.");
        if (itens.size() > 30) throw new ErroHttp(400, "Itens demais no pedido.");

        long total = 0;
        List<Linha> linhas = new ArrayList<>();
        Set<Long> vistos = new HashSet<>();
        for (Object o : itens) {
            Map<?, ?> it = o instanceof Map<?, ?> m ? m : Map.of();
            long id = Validacao.id(it.get("prato_id"));
            double qtd = Validacao.numero(it.get("quantidade"));
            if (!Validacao.inteiro(qtd) || qtd < 1 || qtd > 50) throw new ErroHttp(400, "Quantidade inválida.");
            if (!vistos.add(id)) throw new ErroHttp(400, "Prato repetido no pedido.");
            Map<String, Object> prato = db.um("SELECT id, nome, preco_centavos FROM pratos WHERE id = ? AND ativo = 1", id);
            if (prato == null) throw new ErroHttp(400, "Um dos pratos não está mais disponível.");
            // o preço vem SEMPRE do banco, nunca do navegador
            total += ((Number) prato.get("preco_centavos")).longValue() * (int) qtd;
            linhas.add(new Linha(prato, (int) qtd, Validacao.texto(it.get("observacao"), 200)));
        }

        String codigo = null;
        long pedidoId = -1;
        for (int n = 0; n < 10 && pedidoId < 0; n++) {
            codigo = gerarCodigo();
            try {
                pedidoId = db.inserir("INSERT INTO pedidos (codigo, cliente_token, nome_cliente, telefone, observacao, forma_pagamento, total_centavos) VALUES (?,?,?,?,?,?,?)",
                        codigo, token, nome, telefone.isEmpty() ? null : telefone, observacao.isEmpty() ? null : observacao, pagamento, total);
            } catch (DuplicateKeyException e) { /* código repetido: tenta outro */ }
        }
        if (pedidoId < 0) throw new ErroHttp(500, "Não foi possível gerar o código do pedido.");

        for (Linha l : linhas) {
            db.exec("INSERT INTO itens_pedido (pedido_id, prato_id, nome_prato, preco_centavos, quantidade, observacao) VALUES (?,?,?,?,?,?)",
                    pedidoId, l.prato().get("id"), l.prato().get("nome"), l.prato().get("preco_centavos"), l.qtd(), l.obs().isEmpty() ? null : l.obs());
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("codigo", codigo);
        r.put("total_centavos", total);
        r.put("status", "recebido");
        return r;
    }

    private Map<String, Object> comItens(Map<String, Object> p) {
        p.put("itens", db.lista("SELECT prato_id, nome_prato, preco_centavos, quantidade, observacao FROM itens_pedido WHERE pedido_id = ? ORDER BY id", p.get("id")));
        return p;
    }

    public Map<String, Object> buscarPorCodigo(String codigo) {
        Map<String, Object> p = db.um("SELECT id, codigo, nome_cliente, forma_pagamento, status, total_centavos, observacao, criado_em, atualizado_em "
                + "FROM pedidos WHERE codigo = ?", codigo.toUpperCase());
        if (p == null) throw new ErroHttp(404, "Pedido não encontrado.");
        comItens(p);
        p.remove("id");
        return p;
    }

    public List<Map<String, Object>> doAparelho(String token) {
        if (token == null || token.isEmpty()) return List.of();
        List<Map<String, Object>> pedidos = db.lista("SELECT id, codigo, status, total_centavos, criado_em FROM pedidos WHERE cliente_token = ? ORDER BY id DESC LIMIT 50", token);
        for (Map<String, Object> p : pedidos) {
            p.put("itens", db.lista("SELECT prato_id, nome_prato, quantidade FROM itens_pedido WHERE pedido_id = ?", p.get("id")));
            p.remove("id");
        }
        return pedidos;
    }

    public List<Map<String, Object>> listarEquipe(String filtro) {
        String f = filtro == null || filtro.isEmpty() ? "ativos" : filtro;
        List<Map<String, Object>> pedidos;
        if (f.equals("ativos")) pedidos = db.lista("SELECT * FROM pedidos WHERE status IN ('recebido','em_preparo','pronto') ORDER BY id DESC LIMIT 200");
        else if (STATUS.contains(f)) pedidos = db.lista("SELECT * FROM pedidos WHERE status = ? ORDER BY id DESC LIMIT 200", f);
        else pedidos = db.lista("SELECT * FROM pedidos ORDER BY id DESC LIMIT 200");
        pedidos.forEach(this::comItens);
        return pedidos;
    }

    public Map<String, Object> mudarStatus(Object idTexto, Object status) {
        if (!(status instanceof String s) || !STATUS.contains(s)) throw new ErroHttp(400, "Status inválido.");
        long id = Validacao.id(idTexto);
        if (!db.existe("SELECT 1 FROM pedidos WHERE id = ?", id)) throw new ErroHttp(404, "Pedido não encontrado.");
        db.exec("UPDATE pedidos SET status = ?, atualizado_em = NOW() WHERE id = ?", s, id);
        return Map.of("ok", true);
    }
}
