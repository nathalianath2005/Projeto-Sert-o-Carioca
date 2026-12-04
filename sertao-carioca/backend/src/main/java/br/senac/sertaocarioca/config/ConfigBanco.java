package br.senac.sertaocarioca.config;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lê o arquivo config-banco.env (o MESMO da versão anterior) e monta a conexão JDBC com o MySQL.
 * Também traduz os erros de conexão para mensagens em português.
 */
public final class ConfigBanco {

    /** Configuração usada pelo sistema (preenchida no início do main). */
    private static ConfigBanco atual;

    public final String host;
    public final int porta;
    public final String banco;
    public final String usuario;
    public final String senha;
    public final boolean ssl;
    public final Path arquivo;     // onde o config-banco.env foi encontrado (ou null)
    private final String portaTexto;

    private ConfigBanco(Map<String, String> v, Path arquivo) {
        this.host = valor(v, "DB_HOST", "edumysql.acesso.rj.senac.br");
        this.portaTexto = valor(v, "DB_PORT", "3306");
        int p;
        try { p = Integer.parseInt(portaTexto.trim()); } catch (NumberFormatException e) { p = -1; }
        this.porta = p;
        this.banco = valor(v, "DB_NAME", "20262m.prjint4_nordestino");
        this.usuario = valor(v, "DB_USER", "");
        this.senha = v.getOrDefault("DB_PASSWORD", "");
        this.ssl = valor(v, "DB_SSL", "false").matches("(?i)1|true|sim");
        this.arquivo = arquivo;
    }

    private static String valor(Map<String, String> v, String chave, String padrao) {
        String s = v.get(chave);
        return s == null || s.isBlank() ? padrao : s.trim();
    }

    public static ConfigBanco atual() { return atual; }

    /** Procura o config-banco.env na pasta atual e na pasta de cima (quando roda de dentro de "backend"). */
    public static ConfigBanco carregar() {
        Path aqui = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        List<Path> candidatos = aqui.getParent() == null
                ? List.of(aqui.resolve("config-banco.env"))
                : List.of(aqui.resolve("config-banco.env"), aqui.getParent().resolve("config-banco.env"));
        Map<String, String> valores = new HashMap<>();
        Path achado = null;
        for (Path c : candidatos) {
            if (Files.isRegularFile(c)) {
                achado = c;
                try { valores.putAll(lerEnv(c)); } catch (IOException e) { /* segue com o padrão */ }
                break;
            }
        }
        // variáveis de ambiente têm prioridade sobre o arquivo
        for (String k : List.of("DB_HOST", "DB_PORT", "DB_NAME", "DB_USER", "DB_PASSWORD", "DB_SSL")) {
            String env = System.getenv(k);
            if (env != null) valores.put(k, env);
        }
        atual = new ConfigBanco(valores, achado);
        return atual;
    }

    /** Lê linhas CHAVE=valor (ignora comentários com #). Aceita valor entre aspas. */
    static Map<String, String> lerEnv(Path arq) throws IOException {
        Map<String, String> m = new HashMap<>();
        String conteudo = Files.readString(arq, StandardCharsets.UTF_8);
        if (conteudo.startsWith("﻿")) conteudo = conteudo.substring(1); // BOM do Bloco de Notas
        for (String linha : conteudo.split("\\r?\\n")) {
            String l = linha.trim();
            if (l.isEmpty() || l.startsWith("#")) continue;
            int i = l.indexOf('=');
            if (i < 1) continue;
            String chave = l.substring(0, i).trim();
            String valor = l.substring(i + 1).trim();
            if (valor.length() >= 2 && ((valor.startsWith("\"") && valor.endsWith("\"")) || (valor.startsWith("'") && valor.endsWith("'")))) {
                valor = valor.substring(1, valor.length() - 1);
            }
            m.put(chave, valor);
        }
        return m;
    }

    public String destino() { return host + ":" + porta + " (banco " + banco + ")"; }

    public String servidor() { return host + ":" + porta; }

    public String urlJdbc() { return urlJdbc(true); }

    /** comBanco = false conecta só no servidor (usado para criar o banco quando ele ainda não existe). */
    String urlJdbc(boolean comBanco) {
        return "jdbc:mysql://" + host + ":" + porta + "/" + (comBanco ? banco : "")
                + "?useUnicode=true&characterEncoding=UTF-8"
                + "&allowPublicKeyRetrieval=true"     // necessário para o login padrão do MySQL 8 sem SSL
                + "&sslMode=" + (ssl ? "REQUIRED" : "DISABLED")
                + "&tinyInt1isBit=false"              // TINYINT(1) volta como 0/1, igual no HeidiSQL
                + "&connectTimeout=15000";
    }

    /** Propriedades passadas ao Spring para montar o pool de conexões. */
    public Map<String, Object> propriedadesSpring() {
        Map<String, Object> p = new HashMap<>();
        p.put("spring.datasource.url", urlJdbc());
        p.put("spring.datasource.username", usuario);
        p.put("spring.datasource.password", senha);
        return p;
    }

    /** Testa a conexão antes de subir o Spring. Devolve a versão do MySQL ou lança ErroInicio com mensagem amigável. */
    public String testarConexao() {
        if (usuario.isEmpty()) {
            throw new ErroInicio("Falta preencher o usuário do banco.\nAbra o arquivo \"config-banco.env\" (pode ser no Bloco de Notas) e preencha DB_USER e DB_PASSWORD com os mesmos dados que você usa no HeidiSQL."
                    + (arquivo == null ? "\n(Não encontrei o config-banco.env. Ele deve ficar na pasta principal do projeto, ao lado das pastas backend e frontend.)" : ""));
        }
        if (porta < 1 || porta > 65535) {
            throw new ErroInicio("A porta \"" + portaTexto + "\" no config-banco.env é inválida. O MySQL usa a porta 3306.");
        }
        try {
            return versao();
        } catch (SQLException e) {
            // Banco não existe (comum num MySQL local, como XAMPP): tenta criar. No servidor da faculdade ele já existe.
            if (e.getErrorCode() == 1049) {
                try (Connection c = DriverManager.getConnection(urlJdbc(false), usuario, senha);
                     Statement st = c.createStatement()) {
                    st.execute("CREATE DATABASE IF NOT EXISTS `" + banco.replace("`", "``") + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                    String v = versao();
                    System.out.println("  ✔ Banco \"" + banco + "\" criado.");
                    return v;
                } catch (SQLException semPermissao) { /* mostra a mensagem original */ }
            }
            throw new ErroInicio(traduzir(e), e);
        }
    }

    private String versao() throws SQLException {
        try (Connection c = DriverManager.getConnection(urlJdbc(), usuario, senha);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT VERSION()")) {
            rs.next();
            return rs.getString(1);
        }
    }

    /** Mensagens em português para os erros mais comuns de conexão. */
    public String traduzir(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof UnknownHostException)
                return "Não encontrei o servidor \"" + host + "\". Confira o nome do servidor e se você está com internet/rede da faculdade (ou VPN, se ela exigir).";
            if (t instanceof ConnectException)
                return "O servidor " + host + " recusou a conexão na porta " + porta + ". Confira a porta no arquivo config-banco.env (e, se for MySQL local, se ele está ligado).";
            if (t instanceof SocketTimeoutException)
                return "O servidor " + host + " não respondeu a tempo. Muito provável que ele só aceite conexões dentro da rede da faculdade (ou com VPN).";
            if (t instanceof javax.net.ssl.SSLException)
                return "Problema na conexão segura (SSL). Tente trocar DB_SSL no arquivo config-banco.env.";
            if (t instanceof SQLException s) {
                switch (s.getErrorCode()) {
                    case 1045: return "Usuário ou senha do banco incorretos. Confira DB_USER e DB_PASSWORD no arquivo config-banco.env (use os mesmos dados do HeidiSQL).";
                    case 1044: return "Seu usuário não tem permissão para acessar o banco \"" + banco + "\".";
                    case 1049: return "O banco \"" + banco + "\" não existe nesse servidor (e seu usuário não pode criá-lo). Confira DB_NAME no arquivo config-banco.env.";
                    case 1142: case 1227: return "Seu usuário não tem permissão para criar/alterar tabelas. Abra o HeidiSQL e rode os arquivos database/schema.mysql.sql e depois database/seed.sql (veja o LEIA-ME), ou peça a permissão ao professor.";
                    case 1130: return "O servidor não aceita conexões deste computador/rede. Tente pela rede da faculdade ou peça liberação.";
                    case 1129: return "O servidor bloqueou este computador por tentativas de conexão com erro. Peça o desbloqueio ao suporte da faculdade.";
                    case 3159: return "O servidor exige conexão segura (SSL). Coloque DB_SSL=true no arquivo config-banco.env.";
                    default: break;
                }
            }
        }
        String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        if (msg.contains("Communications link failure"))
            return "Não consegui me comunicar com o servidor " + host + ":" + porta + ". Verifique se está na rede da faculdade/VPN (ou se o MySQL local está ligado).";
        return "Não foi possível conectar ao banco: " + msg;
    }

    /** Erro na inicialização, com mensagem pronta para mostrar no terminal. */
    public static class ErroInicio extends RuntimeException {
        public ErroInicio(String msg) { super(msg); }
        public ErroInicio(String msg, Throwable causa) { super(msg, causa); }
    }
}
