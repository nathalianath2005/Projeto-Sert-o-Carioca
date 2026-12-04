package br.senac.sertaocarioca.api;

import br.senac.sertaocarioca.banco.Db;
import br.senac.sertaocarioca.erro.ErroHttp;
import br.senac.sertaocarioca.util.Validacao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Regras do cardápio (pratos, ingredientes, categorias) e das informações do restaurante. */
@Service
public class CardapioService {

    /** Pratos + nome da categoria + quantos já foram vendidos (pedidos não cancelados). */
    static final String SQL_PRATOS = """
            SELECT p.id, p.nome, p.descricao, p.preco_centavos, p.imagem_url, p.cor, p.destaque, p.ativo,
                   p.categoria_id, c.nome AS categoria,
                   CAST(COALESCE((SELECT SUM(i.quantidade) FROM itens_pedido i JOIN pedidos o ON o.id = i.pedido_id
                                  WHERE i.prato_id = p.id AND o.status <> 'cancelado'), 0) AS UNSIGNED) AS vendidos
            FROM pratos p JOIN categorias c ON c.id = p.categoria_id""";

    static final List<String> CHAVES_RESTAURANTE = List.of("nome", "slogan", "historia_titulo1", "historia_texto1",
            "historia_titulo2", "historia_texto2", "historia_titulo3", "historia_texto3", "endereco_nome",
            "endereco_linha", "referencia", "horario", "telefone", "mapa_busca");
    private static final Set<String> OBRIGATORIOS = Set.of("nome", "historia_titulo1", "historia_titulo2", "historia_titulo3");

    private static final Pattern COR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final Pattern IMAGEM_LOCAL = Pattern.compile("^/uploads/[\\w.-]+$");

    private final Db db;

    public CardapioService(Db db) { this.db = db; }

    // ---------- leitura ----------

    public Map<String, Object> configuracoes() {
        Map<String, Object> o = new LinkedHashMap<>();
        for (Map<String, Object> r : db.lista("SELECT chave, valor FROM configuracoes")) o.put(String.valueOf(r.get("chave")), r.get("valor"));
        return o;
    }

    public List<Map<String, Object>> categorias() {
        return db.lista("SELECT id, nome FROM categorias ORDER BY ordem");
    }

    public List<Map<String, Object>> pratosAtivos() {
        return db.lista(SQL_PRATOS + " WHERE p.ativo = 1 ORDER BY c.ordem, p.id");
    }

    public List<Map<String, Object>> maisPedidos() {
        return db.lista(SQL_PRATOS + " WHERE p.ativo = 1 AND c.nome = 'Pratos' ORDER BY vendidos DESC, p.destaque DESC, p.id LIMIT 3");
    }

    public List<Map<String, Object>> todosPratos() {
        return db.lista(SQL_PRATOS + " ORDER BY p.ativo DESC, c.ordem, p.id");
    }

    /** Um prato com a lista de ingredientes. somenteAtivo = true para a tela do cliente. */
    public Map<String, Object> prato(Object idTexto, boolean somenteAtivo) {
        long id = Validacao.id(idTexto);
        Map<String, Object> p = db.um(SQL_PRATOS + " WHERE p.id = ?" + (somenteAtivo ? " AND p.ativo = 1" : ""), id);
        if (p == null) throw new ErroHttp(404, "Prato não encontrado.");
        p.put("ingredientes", ingredientes(id));
        return p;
    }

    private List<String> ingredientes(long pratoId) {
        return db.jdbc().queryForList("SELECT i.nome FROM prato_ingredientes pi JOIN ingredientes i ON i.id = pi.ingrediente_id "
                + "WHERE pi.prato_id = ? ORDER BY i.id", String.class, pratoId);
    }

    // ---------- equipe ----------

    private record DadosPrato(long categoriaId, String nome, String descricao, int precoCentavos, String imagemUrl,
                              String cor, int destaque, int ativo) {}

    private DadosPrato lerPrato(Map<String, Object> b) {
        long categoriaId = Validacao.id(b.get("categoria_id"));
        if (!db.existe("SELECT 1 FROM categorias WHERE id = ?", categoriaId)) throw new ErroHttp(400, "Categoria inválida.");
        Object corBruta = b.get("cor");
        String cor = corBruta instanceof String s && COR.matcher(s).matches() ? s : "#C98A5B";
        String imagem = Validacao.verdadeiro(b.get("imagem_url")) ? Validacao.texto(b.get("imagem_url"), 300) : null;
        if (imagem != null && imagem.isEmpty()) imagem = null;
        if (imagem != null && !IMAGEM_LOCAL.matcher(imagem).matches() && !imagem.startsWith("https://"))
            throw new ErroHttp(400, "Endereço da imagem inválido.");
        Object ativo = b.get("ativo");
        boolean desativado = Boolean.FALSE.equals(ativo) || (ativo instanceof Number n && n.doubleValue() == 0);
        return new DadosPrato(categoriaId,
                Validacao.texto(b.get("nome"), 80, true, "Nome do prato"),
                Validacao.texto(b.get("descricao"), 300),
                Validacao.paraCentavos(b.get("preco")),
                imagem, cor,
                Validacao.verdadeiro(b.get("destaque")) ? 1 : 0,
                desativado ? 0 : 1);
    }

    private void salvarIngredientes(long pratoId, Object lista) {
        db.exec("DELETE FROM prato_ingredientes WHERE prato_id = ?", pratoId);
        if (!(lista instanceof List<?> itens)) return;
        Set<String> vistos = new HashSet<>();
        for (Object bruto : itens) {
            String nome = Validacao.texto(bruto, 60);
            if (nome.isEmpty() || !vistos.add(nome.toLowerCase())) continue;
            db.exec("INSERT IGNORE INTO ingredientes (nome) VALUES (?)", nome);
            Map<String, Object> ing = db.um("SELECT id FROM ingredientes WHERE nome = ?", nome);
            db.exec("INSERT IGNORE INTO prato_ingredientes (prato_id, ingrediente_id) VALUES (?,?)", pratoId, ing.get("id"));
        }
    }

    @Transactional
    public Map<String, Object> criarPrato(Map<String, Object> b) {
        DadosPrato p = lerPrato(b);
        long id = db.inserir("INSERT INTO pratos (categoria_id, nome, descricao, preco_centavos, imagem_url, cor, destaque, ativo) VALUES (?,?,?,?,?,?,?,?)",
                p.categoriaId(), p.nome(), p.descricao(), p.precoCentavos(), p.imagemUrl(), p.cor(), p.destaque(), p.ativo());
        salvarIngredientes(id, b.get("ingredientes"));
        return Map.of("id", id);
    }

    @Transactional
    public Map<String, Object> alterarPrato(Object idTexto, Map<String, Object> b) {
        long id = Validacao.id(idTexto);
        if (!db.existe("SELECT 1 FROM pratos WHERE id = ?", id)) throw new ErroHttp(404, "Prato não encontrado.");
        DadosPrato p = lerPrato(b);
        db.exec("UPDATE pratos SET categoria_id=?, nome=?, descricao=?, preco_centavos=?, imagem_url=?, cor=?, destaque=?, ativo=? WHERE id=?",
                p.categoriaId(), p.nome(), p.descricao(), p.precoCentavos(), p.imagemUrl(), p.cor(), p.destaque(), p.ativo(), id);
        salvarIngredientes(id, b.get("ingredientes"));
        return Map.of("id", id);
    }

    public Map<String, Object> ativarPrato(Object idTexto, Map<String, Object> b) {
        long id = Validacao.id(idTexto);
        if (!db.existe("SELECT 1 FROM pratos WHERE id = ?", id)) throw new ErroHttp(404, "Prato não encontrado.");
        db.exec("UPDATE pratos SET ativo = ? WHERE id = ?", Validacao.verdadeiro(b.get("ativo")) ? 1 : 0, id);
        return Map.of("ok", true);
    }

    public Map<String, Object> apagarPrato(Object idTexto) {
        long id = Validacao.id(idTexto);
        if (db.existe("SELECT 1 FROM itens_pedido WHERE prato_id = ? LIMIT 1", id))
            throw new ErroHttp(409, "Este prato já foi pedido e não pode ser apagado. Use \"Desativar\" para escondê-lo do cardápio.");
        if (db.exec("DELETE FROM pratos WHERE id = ?", id) == 0) throw new ErroHttp(404, "Prato não encontrado.");
        return Map.of("ok", true);
    }

    @Transactional
    public Map<String, Object> salvarRestaurante(Map<String, Object> b) {
        for (String k : CHAVES_RESTAURANTE) {
            if (!b.containsKey(k)) continue;
            String v = Validacao.texto(b.get(k), 2000);
            if (OBRIGATORIOS.contains(k) && v.isEmpty()) throw new ErroHttp(400, "Há um campo obrigatório vazio.");
            db.exec("INSERT INTO configuracoes (chave, valor) VALUES (?,?) ON DUPLICATE KEY UPDATE valor = VALUES(valor)", k, v);
        }
        return configuracoes();
    }
}
