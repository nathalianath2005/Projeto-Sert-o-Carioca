package br.senac.sertaocarioca.util;

import br.senac.sertaocarioca.erro.ErroHttp;

import java.util.Map;

/** Conferências dos dados que chegam do navegador (mesmas regras da versão anterior). */
public final class Validacao {

    private Validacao() {}

    /** Texto sem espaços nas pontas, com tamanho máximo e, se pedido, obrigatório. */
    public static String texto(Object v, int max, boolean obrigatorio, String rotulo) {
        String t = v == null ? "" : String.valueOf(v).trim();
        if (obrigatorio && t.isEmpty()) throw new ErroHttp(400, rotulo + " é obrigatório.");
        if (t.length() > max) throw new ErroHttp(400, rotulo + " deve ter no máximo " + max + " caracteres.");
        return t;
    }

    public static String texto(Object v, int max) { return texto(v, max, false, "Campo"); }

    /** Converte para número como o Number() do JavaScript ("" e null viram 0; texto inválido vira NaN). */
    public static double numero(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof Boolean b) return b ? 1 : 0;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return Double.NaN; }
    }

    /** Número inteiro (id) ou -1 quando não é um inteiro válido. */
    public static long id(Object v) {
        double d = numero(v);
        return Double.isFinite(d) && d == Math.rint(d) && d >= 0 && d < 1e15 ? (long) d : -1;
    }

    public static boolean inteiro(double d) { return Double.isFinite(d) && d == Math.rint(d); }

    /** "Verdadeiro" no sentido do JavaScript (true, 1, "x"...). */
    public static boolean verdadeiro(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) return n.doubleValue() != 0 && !Double.isNaN(n.doubleValue());
        return !String.valueOf(v).isEmpty();
    }

    /**
     * Preço em reais para centavos. Aceita "58,90", "58.90", "1.234,56", "R$ 58,90" e 58.9.
     */
    public static int paraCentavos(Object v) {
        double n;
        if (v instanceof Number num) n = num.doubleValue();
        else {
            String s = (v == null ? "" : String.valueOf(v)).replaceAll("R\\$|\\s", "");
            if (s.contains(",")) s = s.replace(".", "").replace(",", ".");      // padrão brasileiro: 1.234,56
            else if (s.matches("\\d{1,3}(\\.\\d{3})+")) s = s.replace(".", "");  // "1.234" = mil duzentos e trinta e quatro
            n = s.matches("\\d+(\\.\\d+)?") ? Double.parseDouble(s) : Double.NaN;
        }
        if (!Double.isFinite(n) || n <= 0 || n > 100000) throw new ErroHttp(400, "Preço inválido. Use o formato 58,90.");
        return (int) Math.round(n * 100);
    }

    /** Corpo vazio vira mapa vazio. */
    public static Map<String, Object> corpo(Map<String, Object> b) { return b == null ? Map.of() : b; }
}
