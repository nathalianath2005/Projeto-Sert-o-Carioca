package br.senac.sertaocarioca.seguranca;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Sessões da equipe (ficam na memória do servidor; reiniciar o sistema desloga todo mundo). */
@Component
public class Sessoes {

    public record Sessao(long usuarioId, String nome, long expira, String token) {}

    private static final long DURACAO = 12L * 3600_000; // 12 horas
    private final Map<String, Sessao> sessoes = new ConcurrentHashMap<>();
    private final Map<String, long[]> tentativas = new ConcurrentHashMap<>(); // ip -> {quantidade, até quando}
    private final SecureRandom aleatorio = new SecureRandom();

    public Sessao criar(long usuarioId, String nome) {
        byte[] b = new byte[24];
        aleatorio.nextBytes(b);
        String token = HexFormat.of().formatHex(b);
        Sessao s = new Sessao(usuarioId, nome, System.currentTimeMillis() + DURACAO, token);
        sessoes.put(token, s);
        return s;
    }

    public Sessao obter(String cabecalho) {
        if (cabecalho == null) return null;
        String token = cabecalho.replaceFirst("(?i)^Bearer\\s+", "");
        Sessao s = sessoes.get(token);
        if (s == null) return null;
        if (s.expira() < System.currentTimeMillis()) { sessoes.remove(token); return null; }
        return s;
    }

    public void encerrar(String token) { sessoes.remove(token); }

    // ---- limite de 5 tentativas de login erradas por minuto ----
    public boolean bloqueado(String ip) {
        long[] t = tentativas.get(ip);
        return t != null && t[0] >= 5 && t[1] > System.currentTimeMillis();
    }

    public void errou(String ip) {
        long agora = System.currentTimeMillis();
        tentativas.compute(ip, (k, t) -> new long[] { (t != null && t[1] > agora ? t[0] : 0) + 1, agora + 60_000 });
    }

    public void acertou(String ip) { tentativas.remove(ip); }
}
