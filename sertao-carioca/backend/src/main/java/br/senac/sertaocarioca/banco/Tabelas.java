package br.senac.sertaocarioca.banco;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tabelas do sistema e suas colunas (para conferir a estrutura e como lista permitida no Painel). */
public final class Tabelas {

    private Tabelas() {}

    public static final Map<String, List<String>> COLUNAS = new LinkedHashMap<>();
    static {
        COLUNAS.put("categorias", List.of("id", "nome", "ordem"));
        COLUNAS.put("pratos", List.of("id", "categoria_id", "nome", "descricao", "preco_centavos", "imagem_url", "cor", "destaque", "ativo", "criado_em"));
        COLUNAS.put("ingredientes", List.of("id", "nome"));
        COLUNAS.put("prato_ingredientes", List.of("prato_id", "ingrediente_id"));
        COLUNAS.put("pedidos", List.of("id", "codigo", "cliente_token", "nome_cliente", "telefone", "observacao", "forma_pagamento", "status", "total_centavos", "criado_em", "atualizado_em"));
        COLUNAS.put("itens_pedido", List.of("id", "pedido_id", "prato_id", "nome_prato", "preco_centavos", "quantidade", "observacao"));
        COLUNAS.put("usuarios", List.of("id", "usuario", "nome", "senha_hash", "salt", "papel", "criado_em"));
        COLUNAS.put("configuracoes", List.of("chave", "valor"));
    }

    public static final List<String> NOMES = List.copyOf(COLUNAS.keySet());

    /** Ordem para a cópia .sql (respeita as chaves estrangeiras). */
    public static final List<String> ORDEM_COPIA = List.of("categorias", "ingredientes", "pratos", "prato_ingredientes",
            "usuarios", "configuracoes", "pedidos", "itens_pedido");

    /** "'categorias','pratos',..." para usar em IN (...). Só nomes fixos daqui, nunca texto do usuário. */
    public static String listaSql() {
        StringBuilder sb = new StringBuilder();
        for (String n : NOMES) sb.append(sb.length() == 0 ? "" : ",").append('\'').append(n).append('\'');
        return sb.toString();
    }
}
