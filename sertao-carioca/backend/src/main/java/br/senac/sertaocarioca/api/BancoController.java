package br.senac.sertaocarioca.api;

import br.senac.sertaocarioca.banco.Db;
import br.senac.sertaocarioca.banco.Tabelas;
import br.senac.sertaocarioca.config.ConfigBanco;
import br.senac.sertaocarioca.erro.ErroHttp;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Aba "Banco de dados" do Painel: ver tabelas, consultar (somente SELECT) e baixar cópia .sql. */
@RestController
public class BancoController {

    private static final Set<String> COLUNAS_SECRETAS = Set.of("senha_hash", "salt");
    private static final Pattern COMECA_COM_SELECT = Pattern.compile("^(?i)(select|with)\\b.*", Pattern.DOTALL);
    private static final Pattern PROIBIDO = Pattern.compile("(?i)\\binto\\s+(outfile|dumpfile|@)|\\bfor\\s+update\\b|\\block\\s+in\\s+share\\s+mode\\b");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Db db;

    public BancoController(Db db) { this.db = db; }

    private static List<Map<String, Object>> esconder(List<Map<String, Object>> linhas) {
        for (Map<String, Object> l : linhas)
            for (String k : l.keySet()) if (COLUNAS_SECRETAS.contains(k.toLowerCase())) l.put(k, "••••••••");
        return linhas;
    }

    @GetMapping("/api/admin/banco")
    public Map<String, Object> info() {
        ConfigBanco cfg = ConfigBanco.atual();
        List<Map<String, Object>> cols = db.lista("SELECT table_name AS tabela, column_name AS nome, column_type AS tipo, column_key AS chave, is_nullable AS nulo "
                + "FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name IN (" + Tabelas.listaSql() + ") "
                + "ORDER BY table_name, ordinal_position");
        List<Map<String, Object>> tabelas = new ArrayList<>();
        for (String nome : Tabelas.NOMES) {
            List<Map<String, Object>> colunas = new ArrayList<>();
            for (Map<String, Object> c : cols) {
                if (!String.valueOf(c.get("tabela")).equalsIgnoreCase(nome)) continue;
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("nome", texto(c.get("nome")));
                col.put("tipo", texto(c.get("tipo")));
                col.put("chave", "PRI".equals(texto(c.get("chave"))) ? 1 : 0);
                col.put("obrigatorio", "NO".equals(texto(c.get("nulo"))) ? 1 : 0);
                colunas.add(col);
            }
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("nome", nome);
            t.put("linhas", db.contar("SELECT COUNT(*) FROM `" + nome + "`"));
            t.put("colunas", colunas);
            tabelas.add(t);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("servidor", cfg.servidor());
        r.put("banco", cfg.banco);
        r.put("versao", db.jdbc().queryForObject("SELECT VERSION()", String.class));
        r.put("usuario", cfg.usuario);
        r.put("tabelas", tabelas);
        return r;
    }

    /** Alguns MySQL devolvem textos do information_schema como bytes. */
    private static String texto(Object v) {
        if (v instanceof byte[] b) return new String(b, StandardCharsets.UTF_8);
        return v == null ? "" : String.valueOf(v);
    }

    @GetMapping("/api/admin/banco/tabela/{nome}")
    public Map<String, Object> tabela(@PathVariable String nome) {
        if (!Tabelas.NOMES.contains(nome)) throw new ErroHttp(404, "Tabela não encontrada.");
        List<Map<String, Object>> linhas = db.lista("SELECT * FROM `" + nome + "` ORDER BY 1 DESC LIMIT 100");
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("colunas", linhas.isEmpty() ? Tabelas.COLUNAS.get(nome) : new ArrayList<>(linhas.get(0).keySet()));
        r.put("linhas", esconder(linhas));
        return r;
    }

    /** Consulta livre, mas só leitura: uma única instrução SELECT/WITH, numa transação READ ONLY desfeita no final. */
    @PostMapping("/api/admin/banco/sql")
    public Map<String, Object> sql(@RequestBody(required = false) Map<String, Object> corpo) {
        Object bruto = corpo == null ? null : corpo.get("sql");
        String sql = (bruto == null ? "" : String.valueOf(bruto)).trim().replaceAll(";+\\s*$", "");
        if (sql.isEmpty()) throw new ErroHttp(400, "Digite uma consulta.");
        if (!COMECA_COM_SELECT.matcher(sql).matches() || sql.contains(";"))
            throw new ErroHttp(400, "Só é permitida UMA consulta que comece com SELECT (somente leitura).");
        if (PROIBIDO.matcher(sql).find()) throw new ErroHttp(400, "Esta consulta não é permitida (somente leitura).");

        final String consulta = sql;
        try {
            return db.jdbc().execute((ConnectionCallback<Map<String, Object>>) con -> {
                try (Statement st = con.createStatement()) {
                    st.execute("START TRANSACTION READ ONLY");
                    try {
                        st.setQueryTimeout(8); // no máximo 8 segundos
                        List<String> colunas = new ArrayList<>();
                        List<Map<String, Object>> linhas = new ArrayList<>();
                        int total = 0;
                        try (ResultSet rs = st.executeQuery(consulta)) {
                            ResultSetMetaData md = rs.getMetaData();
                            for (int i = 1; i <= md.getColumnCount(); i++) if (!colunas.contains(md.getColumnLabel(i))) colunas.add(md.getColumnLabel(i));
                            while (rs.next()) {
                                total++;
                                if (linhas.size() >= 500) continue;
                                Map<String, Object> l = new LinkedHashMap<>();
                                for (int i = 1; i <= md.getColumnCount(); i++) l.put(md.getColumnLabel(i), valorJson(rs.getObject(i)));
                                linhas.add(l);
                            }
                        }
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("colunas", linhas.isEmpty() ? List.of() : colunas);
                        r.put("linhas", esconder(linhas));
                        r.put("total", total);
                        r.put("cortado", total > 500);
                        return r;
                    } finally {
                        st.execute("ROLLBACK");
                    }
                }
            });
        } catch (org.springframework.dao.DataAccessException e) {
            Throwable causa = e.getMostSpecificCause();
            throw new ErroHttp(400, "Erro na consulta: " + (causa.getMessage() == null ? e.getMessage() : causa.getMessage()));
        }
    }

    private static Object valorJson(Object v) {
        if (v instanceof byte[] b) return new String(b, StandardCharsets.UTF_8);
        if (v instanceof java.sql.Timestamp t) return t.toLocalDateTime();
        return v;
    }

    @GetMapping("/api/admin/banco/download")
    public ResponseEntity<byte[]> copia() {
        byte[] dados = gerarCopiaSql().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("application", "sql", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"sertao-carioca-copia.sql\"")
                .body(dados);
    }

    /** Cópia de segurança (CREATE TABLE + INSERTs) que pode ser aberta no HeidiSQL. */
    private String gerarCopiaSql() {
        StringBuilder s = new StringBuilder();
        s.append("-- Cópia do banco ").append(ConfigBanco.atual().banco).append(" — Sertão Carioca\n");
        s.append("-- Gerada em ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))).append('\n');
        s.append("SET NAMES utf8mb4;\nSET FOREIGN_KEY_CHECKS = 0;\n\n");
        for (String t : Tabelas.ORDEM_COPIA) {
            Map<String, Object> criar = db.um("SHOW CREATE TABLE `" + t + "`");
            Object ddl = criar.get("Create Table");
            s.append("DROP TABLE IF EXISTS `").append(t).append("`;\n").append(texto(ddl)).append(";\n\n");
            List<Map<String, Object>> linhas = db.lista("SELECT * FROM `" + t + "`");
            for (int i = 0; i < linhas.size(); i += 100) {
                s.append("INSERT INTO `").append(t).append("` VALUES\n  ");
                List<Map<String, Object>> lote = linhas.subList(i, Math.min(i + 100, linhas.size()));
                for (int j = 0; j < lote.size(); j++) {
                    if (j > 0) s.append(",\n  ");
                    s.append('(');
                    boolean primeiro = true;
                    for (Object v : lote.get(j).values()) {
                        if (!primeiro) s.append(", ");
                        s.append(escapar(v));
                        primeiro = false;
                    }
                    s.append(')');
                }
                s.append(";\n");
            }
            s.append('\n');
        }
        s.append("SET FOREIGN_KEY_CHECKS = 1;\n");
        return s.toString();
    }

    private static String escapar(Object v) {
        if (v == null) return "NULL";
        if (v instanceof Boolean b) return b ? "1" : "0";
        if (v instanceof Number) return v.toString();
        String t;
        if (v instanceof LocalDateTime d) t = d.format(DATA_HORA);
        else if (v instanceof java.sql.Timestamp ts) t = ts.toLocalDateTime().format(DATA_HORA);
        else if (v instanceof LocalDate || v instanceof LocalTime) t = v.toString();
        else if (v instanceof byte[] b) t = new String(b, StandardCharsets.UTF_8);
        else t = v.toString();
        StringBuilder sb = new StringBuilder("'");
        for (char c : t.toCharArray()) {
            switch (c) {
                case '\'' -> sb.append("\\'");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\0' -> sb.append("\\0");
                case '\u001a' -> sb.append("\\Z");
                default -> sb.append(c);
            }
        }
        return sb.append('\'').toString();
    }
}
