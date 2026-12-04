package br.senac.sertaocarioca.banco;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Senhas da equipe guardadas com hash "scrypt" (N=16384, r=8, p=1, 64 bytes), no MESMO formato
 * da versão anterior em Node.js. Assim os usuários que já existem no banco continuam entrando.
 * Implementado só com o Java padrão (sem biblioteca externa).
 */
public final class Senhas {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private Senhas() {}

    /** Resultado de gerarHash: hash e salt em hexadecimal, como ficam nas colunas senha_hash e salt. */
    public record Hash(String hash, String salt) {}

    public static Hash gerarHash(String senha) {
        byte[] s = new byte[16];
        ALEATORIO.nextBytes(s);
        String salt = HEX.formatHex(s);
        return new Hash(calcular(senha, salt), salt);
    }

    public static boolean conferir(String senha, String salt, String hashSalvo) {
        if (senha == null || senha.isEmpty() || salt == null || hashSalvo == null) return false;
        byte[] esperado;
        try { esperado = HEX.parseHex(hashSalvo); } catch (IllegalArgumentException e) { return false; }
        byte[] calculado = HEX.parseHex(calcular(senha, salt));
        return MessageDigest.isEqual(calculado, esperado); // comparação em tempo constante
    }

    /** Igual ao crypto.scryptSync(senha, salt, 64) do Node (o salt é usado como texto). */
    static String calcular(String senha, String salt) {
        byte[] r = scrypt(senha.getBytes(StandardCharsets.UTF_8), salt.getBytes(StandardCharsets.UTF_8), 16384, 8, 1, 64);
        return HEX.formatHex(r);
    }

    // ---------- algoritmo scrypt (RFC 7914) ----------

    static byte[] scrypt(byte[] senha, byte[] salt, int n, int r, int p, int tamanho) {
        byte[] b = pbkdf2(senha, salt, p * 128 * r);
        int[] xy = new int[64 * r];
        int[] v = new int[32 * r * n];
        for (int i = 0; i < p; i++) smix(b, i * 128 * r, r, n, v, xy);
        return pbkdf2(senha, b, tamanho);
    }

    /** PBKDF2-HMAC-SHA256 com 1 iteração (é o que o scrypt usa). */
    private static byte[] pbkdf2(byte[] senha, byte[] salt, int tamanho) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            // SecretKeySpec não aceita chave vazia; senha vazia nunca chega aqui (ver conferir)
            mac.init(new SecretKeySpec(senha, "HmacSHA256"));
            byte[] saida = new byte[tamanho];
            int blocos = (tamanho + 31) / 32;
            for (int i = 1; i <= blocos; i++) {
                mac.update(salt);
                mac.update(new byte[] { (byte) (i >>> 24), (byte) (i >>> 16), (byte) (i >>> 8), (byte) i });
                byte[] u = mac.doFinal();
                int pos = (i - 1) * 32;
                System.arraycopy(u, 0, saida, pos, Math.min(32, tamanho - pos));
            }
            return saida;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void smix(byte[] b, int inicio, int r, int n, int[] v, int[] xy) {
        int tamBloco = 32 * r;
        int[] x = new int[tamBloco];
        for (int k = 0; k < tamBloco; k++) {
            int j = inicio + k * 4;
            x[k] = (b[j] & 0xff) | (b[j + 1] & 0xff) << 8 | (b[j + 2] & 0xff) << 16 | (b[j + 3] & 0xff) << 24;
        }
        for (int i = 0; i < n; i++) {
            System.arraycopy(x, 0, v, i * tamBloco, tamBloco);
            blockMix(x, xy, r);
        }
        for (int i = 0; i < n; i++) {
            int j = x[(2 * r - 1) * 16] & (n - 1);
            for (int k = 0; k < tamBloco; k++) x[k] ^= v[j * tamBloco + k];
            blockMix(x, xy, r);
        }
        for (int k = 0; k < tamBloco; k++) {
            int j = inicio + k * 4;
            b[j] = (byte) x[k];
            b[j + 1] = (byte) (x[k] >>> 8);
            b[j + 2] = (byte) (x[k] >>> 16);
            b[j + 3] = (byte) (x[k] >>> 24);
        }
    }

    private static void blockMix(int[] b, int[] y, int r) {
        int[] x = new int[16];
        System.arraycopy(b, (2 * r - 1) * 16, x, 0, 16);
        for (int i = 0; i < 2 * r; i++) {
            for (int k = 0; k < 16; k++) x[k] ^= b[i * 16 + k];
            salsa8(x);
            System.arraycopy(x, 0, y, i * 16, 16);
        }
        for (int i = 0; i < r; i++) {
            System.arraycopy(y, (2 * i) * 16, b, i * 16, 16);
            System.arraycopy(y, (2 * i + 1) * 16, b, (i + r) * 16, 16);
        }
    }

    private static void salsa8(int[] b) {
        int[] x = b.clone();
        for (int i = 0; i < 8; i += 2) {
            x[4] ^= Integer.rotateLeft(x[0] + x[12], 7);   x[8] ^= Integer.rotateLeft(x[4] + x[0], 9);
            x[12] ^= Integer.rotateLeft(x[8] + x[4], 13);  x[0] ^= Integer.rotateLeft(x[12] + x[8], 18);
            x[9] ^= Integer.rotateLeft(x[5] + x[1], 7);    x[13] ^= Integer.rotateLeft(x[9] + x[5], 9);
            x[1] ^= Integer.rotateLeft(x[13] + x[9], 13);  x[5] ^= Integer.rotateLeft(x[1] + x[13], 18);
            x[14] ^= Integer.rotateLeft(x[10] + x[6], 7);  x[2] ^= Integer.rotateLeft(x[14] + x[10], 9);
            x[6] ^= Integer.rotateLeft(x[2] + x[14], 13);  x[10] ^= Integer.rotateLeft(x[6] + x[2], 18);
            x[3] ^= Integer.rotateLeft(x[15] + x[11], 7);  x[7] ^= Integer.rotateLeft(x[3] + x[15], 9);
            x[11] ^= Integer.rotateLeft(x[7] + x[3], 13);  x[15] ^= Integer.rotateLeft(x[11] + x[7], 18);
            x[1] ^= Integer.rotateLeft(x[0] + x[3], 7);    x[2] ^= Integer.rotateLeft(x[1] + x[0], 9);
            x[3] ^= Integer.rotateLeft(x[2] + x[1], 13);   x[0] ^= Integer.rotateLeft(x[3] + x[2], 18);
            x[6] ^= Integer.rotateLeft(x[5] + x[4], 7);    x[7] ^= Integer.rotateLeft(x[6] + x[5], 9);
            x[4] ^= Integer.rotateLeft(x[7] + x[6], 13);   x[5] ^= Integer.rotateLeft(x[4] + x[7], 18);
            x[11] ^= Integer.rotateLeft(x[10] + x[9], 7);  x[8] ^= Integer.rotateLeft(x[11] + x[10], 9);
            x[9] ^= Integer.rotateLeft(x[8] + x[11], 13);  x[10] ^= Integer.rotateLeft(x[9] + x[8], 18);
            x[12] ^= Integer.rotateLeft(x[15] + x[14], 7); x[13] ^= Integer.rotateLeft(x[12] + x[15], 9);
            x[14] ^= Integer.rotateLeft(x[13] + x[12], 13); x[15] ^= Integer.rotateLeft(x[14] + x[13], 18);
        }
        for (int i = 0; i < 16; i++) b[i] += x[i];
    }
}
