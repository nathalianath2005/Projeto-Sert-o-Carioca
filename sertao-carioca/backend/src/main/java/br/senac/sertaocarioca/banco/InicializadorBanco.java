package br.senac.sertaocarioca.banco;

import br.senac.sertaocarioca.config.ConfigBanco;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Na primeira vez que o sistema liga: cria as tabelas (db/schema.mysql.sql), coloca o cardápio
 * inicial (db/seed.sql) e o usuário "admin" da equipe. Nas outras vezes só confere a estrutura.
 */
@Component
@Order(1)
public class InicializadorBanco implements ApplicationRunner {

    private final Db db;
    private final DataSource dataSource;
    private final TransactionTemplate transacao;

    public InicializadorBanco(Db db, DataSource dataSource, TransactionTemplate transacao) {
        this.db = db;
        this.dataSource = dataSource;
        this.transacao = transacao;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            preparar();
        } catch (ErroEstrutura e) {
            sair(e.getMessage(), null);
        } catch (Exception e) {
            sair(ConfigBanco.atual().traduzir(e), e);
        }
    }

    private void preparar() {
        // 1) cria as tabelas que faltam
        Set<String> existentes = new HashSet<>();
        for (Map<String, Object> r : db.lista("SELECT table_name AS t FROM information_schema.tables WHERE table_schema = DATABASE()")) {
            existentes.add(String.valueOf(r.get("t")).toLowerCase());
        }
        if (!existentes.containsAll(Tabelas.NOMES)) {
            executarScript("db/schema.mysql.sql");
            System.out.println("  ✔ Tabelas criadas.");
        }

        // 2) confere se as tabelas têm as colunas esperadas (evita usar uma tabela antiga com o mesmo nome)
        Map<String, Set<String>> porTabela = new HashMap<>();
        for (Map<String, Object> r : db.lista("SELECT table_name AS t, column_name AS c FROM information_schema.columns "
                + "WHERE table_schema = DATABASE() AND table_name IN (" + Tabelas.listaSql() + ")")) {
            porTabela.computeIfAbsent(String.valueOf(r.get("t")).toLowerCase(), k -> new HashSet<>())
                    .add(String.valueOf(r.get("c")).toLowerCase());
        }
        for (var t : Tabelas.COLUNAS.entrySet()) {
            Set<String> tem = porTabela.getOrDefault(t.getKey(), Set.of());
            List<String> falta = new ArrayList<>();
            for (String c : t.getValue()) if (!tem.contains(c)) falta.add(c);
            if (!falta.isEmpty()) {
                throw new ErroEstrutura("A tabela \"" + t.getKey() + "\" já existe nesse banco, mas com outra estrutura (faltam as colunas: "
                        + String.join(", ", falta) + "). Renomeie ou apague essa tabela no HeidiSQL e rode o sistema de novo.");
            }
        }

        // 3) primeira vez: cardápio inicial (tudo ou nada, numa transação)
        if (db.contar("SELECT COUNT(*) FROM categorias") == 0) {
            transacao.executeWithoutResult(s -> executarScript("db/seed.sql"));
            System.out.println("  ✔ Cardápio inicial cadastrado.");
        }

        // 4) primeira vez: usuário da equipe
        if (db.contar("SELECT COUNT(*) FROM usuarios") == 0) {
            String senha = System.getenv().getOrDefault("ADMIN_PASSWORD", "sertao123");
            Senhas.Hash h = Senhas.gerarHash(senha);
            db.exec("INSERT INTO usuarios (usuario, nome, senha_hash, salt, papel) VALUES (?,?,?,?,?)",
                    "admin", "Equipe Sertão Carioca", h.hash(), h.salt(), "admin");
        }
    }

    private void executarScript(String caminho) {
        ResourceDatabasePopulator p = new ResourceDatabasePopulator(new ClassPathResource(caminho));
        p.setSqlScriptEncoding("UTF-8");
        DatabasePopulatorUtils.execute(p, dataSource); // participa da transação, se houver
    }

    private static void sair(String msg, Exception e) {
        System.err.println("\n  ✖ Não foi possível preparar o banco de dados.\n");
        System.err.println("  " + msg.replace("\n", "\n  "));
        if (e != null) System.err.println("\n  (detalhe técnico: " + e.getMessage() + ")");
        System.err.println();
        System.exit(1);
    }

    private static class ErroEstrutura extends RuntimeException {
        ErroEstrutura(String m) { super(m); }
    }
}
