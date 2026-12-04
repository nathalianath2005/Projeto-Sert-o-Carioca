package br.senac.sertaocarioca.api;

import br.senac.sertaocarioca.banco.Db;
import br.senac.sertaocarioca.banco.Senhas;
import br.senac.sertaocarioca.config.WebConfig;
import br.senac.sertaocarioca.erro.ErroHttp;
import br.senac.sertaocarioca.seguranca.FiltroEquipe;
import br.senac.sertaocarioca.seguranca.Sessoes;
import br.senac.sertaocarioca.util.Validacao;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rotas do Painel da equipe: login, pedidos, cardápio, restaurante e foto. */
@RestController
public class EquipeController {

    private static final Pattern IMAGEM = Pattern.compile("^data:(image/(png|jpeg|webp));base64,([A-Za-z0-9+/=]+)$");

    private final Db db;
    private final Sessoes sessoes;
    private final CardapioService cardapio;
    private final PedidoService pedidos;
    private final SecureRandom aleatorio = new SecureRandom();

    public EquipeController(Db db, Sessoes sessoes, CardapioService cardapio, PedidoService pedidos) {
        this.db = db;
        this.sessoes = sessoes;
        this.cardapio = cardapio;
        this.pedidos = pedidos;
    }

    // ---------- login ----------

    @PostMapping("/api/login")
    public Map<String, Object> login(@RequestBody(required = false) Map<String, Object> corpo, HttpServletRequest req) {
        Map<String, Object> b = Validacao.corpo(corpo);
        String ip = req.getRemoteAddr() == null ? "x" : req.getRemoteAddr();
        if (sessoes.bloqueado(ip)) throw new ErroHttp(429, "Muitas tentativas. Aguarde um minuto.");
        String usuario = b.get("usuario") == null ? "" : String.valueOf(b.get("usuario")).trim().toLowerCase();
        String senha = b.get("senha") == null ? "" : String.valueOf(b.get("senha"));
        Map<String, Object> u = db.um("SELECT * FROM usuarios WHERE usuario = ?", usuario);
        if (u == null || !Senhas.conferir(senha, (String) u.get("salt"), (String) u.get("senha_hash"))) {
            sessoes.errou(ip);
            throw new ErroHttp(401, "Usuário ou senha incorretos.");
        }
        sessoes.acertou(ip);
        Sessoes.Sessao s = sessoes.criar(((Number) u.get("id")).longValue(), (String) u.get("nome"));
        return Map.of("token", s.token(), "nome", s.nome());
    }

    @PostMapping("/api/logout")
    public Map<String, Object> logout(@RequestAttribute(FiltroEquipe.ATRIBUTO) Sessoes.Sessao sessao) {
        sessoes.encerrar(sessao.token());
        return Map.of("ok", true);
    }

    @PostMapping("/api/admin/senha")
    public Map<String, Object> trocarSenha(@RequestBody(required = false) Map<String, Object> corpo,
                                           @RequestAttribute(FiltroEquipe.ATRIBUTO) Sessoes.Sessao sessao) {
        Map<String, Object> b = Validacao.corpo(corpo);
        Map<String, Object> u = db.um("SELECT * FROM usuarios WHERE id = ?", sessao.usuarioId());
        String atual = b.get("atual") == null ? "" : String.valueOf(b.get("atual"));
        if (u == null || !Senhas.conferir(atual, (String) u.get("salt"), (String) u.get("senha_hash")))
            throw new ErroHttp(400, "A senha atual está incorreta.");
        String nova = b.get("nova") == null ? "" : String.valueOf(b.get("nova"));
        if (nova.length() < 6) throw new ErroHttp(400, "A nova senha precisa ter pelo menos 6 caracteres.");
        Senhas.Hash h = Senhas.gerarHash(nova);
        db.exec("UPDATE usuarios SET senha_hash = ?, salt = ? WHERE id = ?", h.hash(), h.salt(), u.get("id"));
        return Map.of("ok", true);
    }

    // ---------- pedidos ----------

    @GetMapping("/api/admin/pedidos")
    public List<Map<String, Object>> pedidos(@RequestParam(required = false) String filtro) { return pedidos.listarEquipe(filtro); }

    @PatchMapping("/api/admin/pedidos/{id}")
    public Map<String, Object> status(@PathVariable String id, @RequestBody(required = false) Map<String, Object> corpo) {
        return pedidos.mudarStatus(id, Validacao.corpo(corpo).get("status"));
    }

    // ---------- cardápio ----------

    @GetMapping("/api/admin/pratos")
    public List<Map<String, Object>> pratos() { return cardapio.todosPratos(); }

    @GetMapping("/api/admin/pratos/{id}")
    public Map<String, Object> prato(@PathVariable String id) { return cardapio.prato(id, false); }

    @PostMapping("/api/admin/pratos")
    public Map<String, Object> criarPrato(@RequestBody(required = false) Map<String, Object> corpo) {
        return cardapio.criarPrato(Validacao.corpo(corpo));
    }

    @PutMapping("/api/admin/pratos/{id}")
    public Map<String, Object> alterarPrato(@PathVariable String id, @RequestBody(required = false) Map<String, Object> corpo) {
        return cardapio.alterarPrato(id, Validacao.corpo(corpo));
    }

    @PatchMapping("/api/admin/pratos/{id}")
    public Map<String, Object> ativarPrato(@PathVariable String id, @RequestBody(required = false) Map<String, Object> corpo) {
        return cardapio.ativarPrato(id, Validacao.corpo(corpo));
    }

    @DeleteMapping("/api/admin/pratos/{id}")
    public Map<String, Object> apagarPrato(@PathVariable String id) { return cardapio.apagarPrato(id); }

    /** Recebe a foto em base64 e grava em backend/uploads. No banco fica só o caminho. */
    @PostMapping("/api/admin/upload")
    public Map<String, Object> upload(@RequestBody(required = false) Map<String, Object> corpo) throws IOException {
        Object dados = Validacao.corpo(corpo).get("dados");
        Matcher m = IMAGEM.matcher(dados == null ? "" : String.valueOf(dados));
        if (!m.matches()) throw new ErroHttp(400, "Envie uma imagem PNG, JPG ou WEBP.");
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(m.group(3)); }
        catch (IllegalArgumentException e) { throw new ErroHttp(400, "Envie uma imagem PNG, JPG ou WEBP."); }
        if (bytes.length > 4_000_000) throw new ErroHttp(400, "A imagem deve ter no máximo 4 MB.");
        byte[] nome = new byte[8];
        aleatorio.nextBytes(nome);
        String arquivo = HexFormat.of().formatHex(nome) + "." + ("jpeg".equals(m.group(2)) ? "jpg" : m.group(2));
        Files.write(WebConfig.pastaUploads().resolve(arquivo), bytes);
        return Map.of("url", "/uploads/" + arquivo);
    }

    // ---------- restaurante ----------

    @PutMapping("/api/admin/restaurante")
    public Map<String, Object> restaurante(@RequestBody(required = false) Map<String, Object> corpo) {
        return cardapio.salvarRestaurante(Validacao.corpo(corpo));
    }
}
