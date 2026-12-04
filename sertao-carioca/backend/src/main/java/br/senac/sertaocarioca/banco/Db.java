package br.senac.sertaocarioca.banco;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

/**
 * Atalhos para o JdbcTemplate. Cada linha volta como um Map (coluna -> valor), e o Spring
 * transforma isso no mesmo JSON que a versão anterior mandava para o React.
 */
@Component
public class Db {

    private final JdbcTemplate jdbc;

    public Db(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public JdbcTemplate jdbc() { return jdbc; }

    /** Linhas de um SELECT. */
    public List<Map<String, Object>> lista(String sql, Object... args) {
        return jdbc.queryForList(sql, args);
    }

    /** Só a primeira linha, ou null. */
    public Map<String, Object> um(String sql, Object... args) {
        List<Map<String, Object>> l = jdbc.queryForList(sql, args);
        return l.isEmpty() ? null : l.get(0);
    }

    public boolean existe(String sql, Object... args) { return um(sql, args) != null; }

    /** INSERT / UPDATE / DELETE: devolve quantas linhas mudaram. */
    public int exec(String sql, Object... args) { return jdbc.update(sql, args); }

    /** INSERT que devolve o id gerado (AUTO_INCREMENT). */
    public long inserir(String sql, Object... args) {
        KeyHolder chave = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        }, chave);
        Number n = chave.getKey();
        if (n == null) throw new IllegalStateException("O banco não devolveu o id gerado.");
        return n.longValue();
    }

    public long contar(String sql, Object... args) {
        Long n = jdbc.queryForObject(sql, Long.class, args);
        return n == null ? 0 : n;
    }
}
